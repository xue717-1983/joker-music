package cn.edu.seig.jokermusic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcPrint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

import javax.sql.DataSource;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Statement;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Explicit opt-in via deploy/lite/verify.ps1. Never load the dump's DROP or INSERT statements.
@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
class LiteBaselineIT {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired DataSource database;
    @Autowired MinioClient minio;
    @Value("${minio.bucket}") String bucket;
    @Value("${minio.endpoint}") String endpoint;

    private void restoreFixture() throws Exception {
        assertTrue(bucket.matches("joker-check-[a-f0-9]{10}"));
        boolean gateway = "true".equals(System.getenv("LITE_GATEWAY_TEST"));
        assertEquals(gateway ? "http://127.0.0.1:29000" : "http://127.0.0.1:19000", endpoint);
        String dump = Files.readString(Path.of("sql/joker_music.sql"));
        var ddl = Pattern.compile("(?ms)^CREATE TABLE `tb_\\w+`[^;]*?^\\) ENGINE[^;]*;").matcher(dump);
        try (var connection = database.getConnection(); var sql = connection.createStatement()) {
            assertEquals("joker_lite", connection.getCatalog());
            String port = gateway ? "23306" : "13306";
            assertTrue(connection.getMetaData().getURL().startsWith("jdbc:mysql://127.0.0.1:" + port + "/joker_lite"));
            assertEquals(0, count(sql, "information_schema.tables WHERE table_schema=DATABASE()"));
            sql.execute("SET FOREIGN_KEY_CHECKS=0");
            try {
                while (ddl.find()) sql.execute(ddl.group());
            } finally {
                sql.execute("SET FOREIGN_KEY_CHECKS=1");
            }
            assertEquals(13, count(sql, "information_schema.tables WHERE table_schema=DATABASE()"));
            sql.execute("INSERT INTO tb_admin(id,username,password) VALUES (1,'liteadmin',MD5('DemoOnly42'))");
            sql.execute("INSERT INTO tb_user(id, username, password, email, create_time, update_time, status) " +
                    "VALUES (1,'liteuser',MD5('DemoOnly42'),'user@example.test',NOW(),NOW(),0)");
            sql.execute("INSERT INTO tb_artist(id,name) VALUES (1,'Fixture Artist')");
            sql.execute("INSERT INTO tb_song(id,artist_id,name,album,release_time,lyric) " +
                    "VALUES (1,1,'Lite Silence','Fixture','2026-01-01','[00:00.00]Lite Silence')");
            for (String table : new String[]{"tb_admin","tb_user","tb_artist","tb_song"}) {
                assertEquals(1, count(sql, table), table);
            }
        }
        minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        String policy = """
                {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},
                "Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/songs/*"]}]}
                """.formatted(bucket);
        minio.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
    }

    private int count(Statement sql, String table) throws Exception {
        try (var rows = sql.executeQuery("SELECT COUNT(*) FROM " + table)) {
            assertTrue(rows.next());
            return rows.getInt(1);
        }
    }

    private JsonNode call(RequestBuilder request) throws Exception {
        var response = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse();
        var result = json.readTree(response.getContentAsByteArray());
        assertEquals(0, result.path("code").asInt(-1), result.path("message").asText());
        return result.path("data");
    }

    private String login(String role, String field, String value) throws Exception {
        return call(post("/" + role + "/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of(field, value, "password", "DemoOnly42")))).asText();
    }

    @Test
    void restoreAndExerciseMusicWorkflow() throws Exception {
        restoreFixture();
        String admin = login("admin", "username", "liteadmin");
        String user = login("user", "email", "user@example.test");
        // 40 MPEG-1 Layer III frames at 128 kb/s, 44.1 kHz, with empty audio data.
        byte[] audio = new byte[417 * 40];
        for (int i = 0; i < audio.length; i += 417) {
            audio[i] = (byte) 0xff;
            audio[i + 1] = (byte) 0xfb;
            audio[i + 2] = (byte) 0x90;
        }
        call(multipart(HttpMethod.PATCH, "/admin/updateSongAudio/1")
                .file(new MockMultipartFile("audio","silence.mp3","audio/mpeg",audio))
                .param("duration", "1.04").header("Authorization", "Bearer " + admin));

        String filter = "{\"pageNum\":1,\"pageSize\":12,\"songName\":\"Silence\"}";
        var search = call(post("/song/getAllSongs").contentType(MediaType.APPLICATION_JSON).content(filter));
        assertEquals(1, search.path("total").asInt());
        assertEquals(1, search.at("/items/0/songId").asInt());
        String url = call(get("/song/getSongDetail/1")).path("audioUrl").asText();
        assertTrue(url.startsWith(endpoint + "/" + bucket + "/songs/"));
        var http = HttpClient.newHttpClient();
        var range = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("Range","bytes=0-416").build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(206, range.statusCode());
        assertArrayEquals(java.util.Arrays.copyOf(audio, 417), range.body());

        String download = call(get("/song/download/1").header("Authorization",user)).asText();
        assertTrue(download.startsWith(url + "?"));
        var file = http.send(HttpRequest.newBuilder(URI.create(download)).timeout(Duration.ofSeconds(10))
                .build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, file.statusCode());
        assertTrue(file.headers().firstValue("Content-Disposition").orElse("").startsWith("attachment"));
        assertArrayEquals(audio, file.body());

        call(post("/favorite/collectSong").param("songId","1").header("Authorization",user));
        var favorites = call(post("/favorite/getFavoriteSongs").header("Authorization",user)
                .contentType(MediaType.APPLICATION_JSON).content(filter));
        assertEquals(1, favorites.at("/items/0/songId").asInt());
        call(delete("/favorite/cancelCollectSong").param("songId","1").header("Authorization",user));
        try (var connection = database.getConnection(); var sql = connection.createStatement()) {
            assertEquals(0, count(sql, "tb_user_favorite"));
        }
    }
}
