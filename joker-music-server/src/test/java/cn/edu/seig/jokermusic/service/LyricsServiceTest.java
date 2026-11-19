package cn.edu.seig.jokermusic.service;

import cn.edu.seig.jokermusic.mapper.ArtistMapper;
import cn.edu.seig.jokermusic.mapper.SongMapper;
import cn.edu.seig.jokermusic.model.entity.Artist;
import cn.edu.seig.jokermusic.model.entity.Song;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LyricsServiceTest {

    private SongMapper songMapper;
    private ArtistMapper artistMapper;
    private LyricsService lyricsService;
    private HttpServer httpServer;

    @BeforeEach
    void setUp() throws Exception {
        songMapper = mock(SongMapper.class);
        artistMapper = mock(ArtistMapper.class);
        lyricsService = new LyricsService(songMapper, artistMapper, new ObjectMapper());
        httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        httpServer.start();
        ReflectionTestUtils.setField(
                lyricsService,
                "lrclibBaseUrl",
                "http://127.0.0.1:" + httpServer.getAddress().getPort() + "/api");
        ReflectionTestUtils.setField(lyricsService, "userAgent", "JokerMusicTest/1.0");
    }

    @AfterEach
    void tearDown() {
        if (httpServer != null) {
            httpServer.stop(0);
        }
    }

    @Test
    void returnsDatabaseLyricsWithoutCallingExternalProvider() {
        Song song = new Song()
                .setSongId(410L)
                .setLyric("[00:01.00]本地歌词");
        when(songMapper.selectById(410L)).thenReturn(song);

        var result = lyricsService.getLyrics(410L);

        assertEquals(0, result.getCode(), result.getMessage());
        assertEquals("[00:01.00]本地歌词", result.getData());
        verify(artistMapper, never()).selectById(any());
    }

    @Test
    void fetchesDurationMatchedSynchronizedLyricsAndCachesThem() {
        String syncedLyrics = "[00:01.00]第一句\n[00:03.50]第二句";
        httpServer.createContext("/api/get", exchange -> {
            byte[] body = ("{\"trackName\":\"倔强\",\"artistName\":\"五月天\","
                    + "\"duration\":262,\"instrumental\":false,"
                    + "\"syncedLyrics\":\"[00:01.00]第一句\\n[00:03.50]第二句\","
                    + "\"plainLyrics\":null}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        Song song = new Song()
                .setSongId(410L)
                .setSongName("倔强")
                .setArtistId(5L)
                .setAlbum("的创世纪")
                .setDuration("261.62");
        when(songMapper.selectById(410L)).thenReturn(song);
        when(artistMapper.selectById(5L)).thenReturn(new Artist().setArtistName("五月天"));
        when(songMapper.updateById(any(Song.class))).thenReturn(1);

        var result = lyricsService.getLyrics(410L);

        assertEquals(0, result.getCode());
        assertEquals(syncedLyrics, result.getData());
        assertTrue(result.getMessage().contains("LRCLIB"));
        verify(songMapper).updateById(any(Song.class));
    }

    @Test
    void rejectsLyricsWithUnmatchedSongMetadata() {
        httpServer.createContext("/api/get", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        httpServer.createContext("/api/search", exchange -> {
            byte[] body = "[{\"trackName\":\"倔强\",\"artistName\":\"五月天\",\"duration\":290,"
                    .concat("\"instrumental\":false,\"syncedLyrics\":\"[00:01.00]错误匹配\"}]")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });

        Song song = new Song()
                .setSongId(410L)
                .setSongName("倔强")
                .setArtistId(5L)
                .setDuration("261.62");
        when(songMapper.selectById(410L)).thenReturn(song);
        when(artistMapper.selectById(5L)).thenReturn(new Artist().setArtistName("五月天"));

        var result = lyricsService.getLyrics(410L);

        assertEquals(1, result.getCode());
        assertEquals("暂无可用歌词", result.getMessage());
        verify(songMapper, never()).updateById(any(Song.class));
    }

    @Test
    void retriesOnceWhenLyricsProviderTemporarilyReturnsServerError() {
        AtomicInteger attempts = new AtomicInteger();
        httpServer.createContext("/api/get", exchange -> {
            if (attempts.incrementAndGet() == 1) {
                exchange.sendResponseHeaders(503, -1);
            } else {
                byte[] body = ("{\"trackName\":\"倔强\",\"artistName\":\"五月天\","
                        + "\"duration\":262,\"instrumental\":false,"
                        + "\"syncedLyrics\":\"[00:01.00]重试后获取到的歌词\"}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });

        Song song = new Song()
                .setSongId(410L)
                .setSongName("倔强")
                .setArtistId(5L)
                .setDuration("261.62");
        when(songMapper.selectById(410L)).thenReturn(song);
        when(artistMapper.selectById(5L)).thenReturn(new Artist().setArtistName("五月天"));
        when(songMapper.updateById(any(Song.class))).thenReturn(1);

        var result = lyricsService.getLyrics(410L);

        assertEquals(0, result.getCode());
        assertEquals("[00:01.00]重试后获取到的歌词", result.getData());
        assertEquals(2, attempts.get());
    }
}
