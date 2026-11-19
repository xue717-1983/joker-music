package cn.edu.seig.jokermusic.service;

import org.springframework.web.multipart.MultipartFile;

public interface MinioService {
    /**
     * 上传文件到 MinIO
     * @param file   要上传的文件
     * @param folder 存储文件的目录
     * @return 文件访问 URL
     */
    String uploadFile(MultipartFile file, String folder);

    /**
     * 删除 MinIO 文件
     * @param fileUrl 文件 URL
     */
    void deleteFile(String fileUrl);

    /**
     * 为指定媒体文件生成短时有效的附件下载地址。
     *
     * @param fileUrl      数据库中保存的媒体 URL
     * @param downloadName 下载文件名
     * @return 预签名下载 URL
     */
    String createDownloadUrl(String fileUrl, String downloadName);

}
