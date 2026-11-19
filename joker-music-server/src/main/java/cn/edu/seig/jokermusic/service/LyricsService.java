package cn.edu.seig.jokermusic.service;

import cn.edu.seig.jokermusic.mapper.ArtistMapper;
import cn.edu.seig.jokermusic.mapper.SongMapper;
import cn.edu.seig.jokermusic.model.entity.Artist;
import cn.edu.seig.jokermusic.model.entity.Song;
import cn.edu.seig.jokermusic.result.Result;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;

/** Loads database lyrics first, then looks up a duration-matched LRCLIB record on demand. */
@Service
public class LyricsService {

    private static final Logger logger = LoggerFactory.getLogger(LyricsService.class);
    private static final String LYRICS_NOT_FOUND = "暂无可用歌词";
    private static final double MAX_DURATION_DIFFERENCE_SECONDS = 3.0;

    private final SongMapper songMapper;
    private final ArtistMapper artistMapper;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${lyrics.lrclib.base-url:https://lrclib.net/api}")
    private String lrclibBaseUrl;

    @Value("${lyrics.lrclib.user-agent:JokerMusic/1.0}")
    private String userAgent;

    public LyricsService(SongMapper songMapper, ArtistMapper artistMapper, ObjectMapper objectMapper) {
        this.songMapper = songMapper;
        this.artistMapper = artistMapper;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public Result<String> getLyrics(Long songId) {
        Song song = songMapper.selectById(songId);
        if (song == null) {
            return Result.error("未找到歌曲");
        }
        if (hasText(song.getLyric())) {
            return Result.success("本地歌词", song.getLyric());
        }

        Artist artist = song.getArtistId() == null ? null : artistMapper.selectById(song.getArtistId());
        String artistName = artist == null ? "" : artist.getArtistName();
        if (!hasText(song.getSongName()) || !hasText(artistName)) {
            return Result.success(LYRICS_NOT_FOUND, "");
        }

        try {
            double duration = parseDuration(song.getDuration());
            JsonNode lyricsRecord = fetchLyrics(song.getSongName(), artistName, duration);
            if (lyricsRecord == null) {
                return Result.error(LYRICS_NOT_FOUND);
            }
            if (lyricsRecord.path("instrumental").asBoolean(false)) {
                return Result.error("纯音乐暂无歌词");
            }

            String lyrics = firstText(lyricsRecord, "syncedLyrics", "plainLyrics");
            if (!hasText(lyrics)) {
                return Result.error(LYRICS_NOT_FOUND);
            }

            songMapper.updateById(new Song().setSongId(songId).setLyric(lyrics));
            return Result.success("LRCLIB 歌词", lyrics);
        } catch (Exception exception) {
            logger.warn("Could not retrieve lyrics for song {}", songId, exception);
            return Result.error("歌词服务暂不可用，请稍后重试");
        }
    }

    private JsonNode fetchLyrics(String title, String artist, double duration) throws Exception {
        if (!Double.isFinite(duration) || duration <= 0) {
            return null;
        }

        try {
            return fetchLyricsOnce(title, artist, duration);
        } catch (IOException | TransientLyricsException exception) {
            logger.warn("Temporary LRCLIB failure; retrying once for {} - {}", artist, title);
            try {
                Thread.sleep(300);
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                throw interruptedException;
            }
            return fetchLyricsOnce(title, artist, duration);
        }
    }

    private JsonNode fetchLyricsOnce(String title, String artist, double duration) throws Exception {
        JsonNode exactMatch = getJson(buildGetUri(title, artist, duration));
        if (isMatchingRecord(exactMatch, title, artist, duration)) {
            return exactMatch;
        }

        URI searchUri = UriComponentsBuilder.fromUriString(lrclibBaseUrl)
                .pathSegment("search")
                .queryParam("track_name", title)
                .queryParam("artist_name", artist)
                .build()
                .encode()
                .toUri();
        JsonNode results = getJson(searchUri);
        if (results == null || !results.isArray()) {
            return null;
        }

        for (JsonNode candidate : results) {
            if (isMatchingRecord(candidate, title, artist, duration)) {
                return candidate;
            }
        }
        return null;
    }

    private URI buildGetUri(String title, String artist, double duration) {
        return UriComponentsBuilder.fromUriString(lrclibBaseUrl)
                .pathSegment("get")
                .queryParam("track_name", title)
                .queryParam("artist_name", artist)
                .queryParam("duration", Math.round(duration))
                .build()
                .encode()
                .toUri();
    }

    private JsonNode getJson(URI uri) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(5))
                .header("Accept", "application/json")
                .header("User-Agent", userAgent)
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 404) {
            return null;
        }
        if (response.statusCode() == 429) {
            throw new IllegalStateException("LRCLIB rate limit reached");
        }
        if (response.statusCode() >= 500) {
            throw new TransientLyricsException("LRCLIB server error: " + response.statusCode());
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body().isBlank()) {
            throw new IllegalStateException("LRCLIB request failed");
        }
        return objectMapper.readTree(response.body());
    }

    private static final class TransientLyricsException extends Exception {
        private TransientLyricsException(String message) {
            super(message);
        }
    }

    private boolean isMatchingRecord(JsonNode record, String title, String artist, double duration) {
        if (record == null || !record.isObject()) {
            return false;
        }
        String recordTitle = record.path("trackName").asText("");
        String recordArtist = record.path("artistName").asText("");
        double recordDuration = record.path("duration").asDouble(Double.NaN);
        return normalize(recordTitle).equals(normalize(title))
                && normalize(recordArtist).equals(normalize(artist))
                && Double.isFinite(recordDuration)
                && Math.abs(recordDuration - duration) <= MAX_DURATION_DIFFERENCE_SECONDS
                && (hasText(record.path("syncedLyrics").asText(null))
                || hasText(record.path("plainLyrics").asText(null)));
    }

    private double parseDuration(String duration) {
        if (!hasText(duration)) {
            return Double.NaN;
        }
        try {
            return Double.parseDouble(duration.trim());
        } catch (NumberFormatException exception) {
            return Double.NaN;
        }
    }

    private String firstText(JsonNode node, String firstField, String secondField) {
        String first = node.path(firstField).asText("");
        if (hasText(first)) {
            return first;
        }
        return node.path(secondField).asText("");
    }

    private String normalize(String value) {
        return value == null
                ? ""
                : value.toLowerCase(Locale.ROOT).replaceAll("[\\p{Punct}\\p{Z}\\s]", "");
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
