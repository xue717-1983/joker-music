package cn.edu.seig.jokermusic.service.impl;

import cn.edu.seig.jokermusic.constant.MessageConstant;
import cn.edu.seig.jokermusic.service.MinioService;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.http.Method;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.UUID;

@Service
public class MinioServiceImpl implements MinioService {

    private final MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucketName;

    @Value("${minio.endpoint}")
    private String endpoint;

    public MinioServiceImpl(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    /**
     * 上传文件到 Minio
     *
     * @param file   文件
     * @param folder 文件夹
     * @return 可访问的 URL
     */
    @Override
    public String uploadFile(MultipartFile file, String folder) {
        try {
            // 生成唯一文件名
            String fileName = folder + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();

            // 获取文件流
            InputStream inputStream = file.getInputStream();

            // 上传文件
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(fileName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            // 返回可访问的 URL
            return endpoint + "/" + bucketName + "/" + fileName;

        } catch (Exception e) {
            throw new RuntimeException(MessageConstant.FILE_UPLOAD + MessageConstant.FAILED + "：" + e.getMessage());
        }
    }

    /**
     * 删除文件
     *
     * @param fileUrl 文件 URL
     */
    @Override
    public void deleteFile(String fileUrl) {
        try {
            // 解析 URL，获取文件路径
            String filePath = fileUrl.replace(endpoint + "/" + bucketName + "/", "");

            // 删除文件
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(filePath)
                            .build()
            );

        } catch (Exception e) {
            throw new RuntimeException("文件删除失败: " + e.getMessage());
        }
    }

    @Override
    public String createDownloadUrl(String fileUrl, String downloadName) {
        try {
            URL sourceUrl = new URL(fileUrl);
            String bucketPrefix = "/" + bucketName + "/";
            String path = sourceUrl.getPath();
            if (path == null || !path.startsWith(bucketPrefix)) {
                throw new IllegalArgumentException("文件 URL 不属于当前媒体存储桶");
            }

            String encodedObjectName = path.substring(bucketPrefix.length()).replace("+", "%2B");
            String objectName = URLDecoder.decode(encodedObjectName, StandardCharsets.UTF_8);
            if (objectName.isBlank()) {
                throw new IllegalArgumentException("文件对象路径为空");
            }

            minioClient.statObject(StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());

            String safeName = sanitizeDownloadName(downloadName);
            String asciiName = safeName.replaceAll("[^\\x20-\\x7E]", "_")
                    .replace("\\", "_")
                    .replace("\"", "_");
            if (asciiName.isBlank()) {
                asciiName = "song.mp3";
            }
            String encodedName = URLEncoder.encode(safeName, StandardCharsets.UTF_8)
                    .replace("+", "%20")
                    .replace("%7E", "~");
            String contentDisposition = "attachment; filename=\"" + asciiName
                    + "\"; filename*=UTF-8''" + encodedName;

            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucketName)
                    .object(objectName)
                    .expiry(5, TimeUnit.MINUTES)
                    .extraQueryParams(Map.of("response-content-disposition", contentDisposition))
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("无法创建歌曲下载链接", e);
        }
    }

    private String sanitizeDownloadName(String downloadName) {
        String safeName = downloadName == null ? "song.mp3" : downloadName;
        safeName = safeName.replaceAll("[\\p{Cntrl}\\\\/:*?<>|]", "_").trim();
        if (safeName.isBlank()) {
            safeName = "song.mp3";
        }
        return safeName.toLowerCase().endsWith(".mp3") ? safeName : safeName + ".mp3";
    }
}
