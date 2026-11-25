package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.UserContext;
import com.afterschool.entity.SysFile;
import com.afterschool.mapper.SysFileMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传：落盘到项目根 uploads/年月/，库里存相对路径 /uploads/...，
 * 前端只用上传组件的展示态渲染，禁止外链。
 */
@Service
public class FileService {

    private static final List<String> ALLOW_EXT = Arrays.asList(
            "jpg", "jpeg", "png", "webp", "gif", "pdf", "doc", "docx", "xls", "xlsx");

    private final SysFileMapper fileMapper;

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public FileService(SysFileMapper fileMapper) {
        this.fileMapper = fileMapper;
    }

    @Transactional
    public Map<String, Object> upload(MultipartFile file, String bizType) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BizException(400, "请选择要上传的文件");
        }
        String origin = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = origin.contains(".")
                ? origin.substring(origin.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOW_EXT.contains(ext)) {
            throw new BizException(400, "不支持的文件类型：" + ext);
        }
        String month = LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMM"));
        Path dir = Paths.get(uploadDir, month).toAbsolutePath().normalize();
        if (!Files.exists(dir)) {
            // 工作目录在 backend/ 下时回退到上一级 uploads
            Path alt = Paths.get("..", uploadDir, month).toAbsolutePath().normalize();
            if (Files.isWritable(alt.getParent() == null ? alt : alt.getParent())) {
                dir = alt;
            }
        }
        Files.createDirectories(dir);
        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = dir.resolve(name);
        file.transferTo(target.toFile());

        String url = "/uploads/" + month + "/" + name;
        SysFile row = new SysFile();
        row.setBizType(bizType == null || bizType.isBlank() ? "common" : bizType);
        row.setOriginName(origin);
        row.setStoragePath(url);
        row.setFileSize(file.getSize());
        row.setMimeType(file.getContentType());
        row.setUploaderId(UserContext.userId());
        row.setCreateTime(LocalDateTime.now());
        fileMapper.insert(row);

        Map<String, Object> data = new HashMap<>();
        data.put("fileId", row.getId());
        data.put("url", url);
        data.put("originName", origin);
        data.put("size", file.getSize());
        return data;
    }
}
