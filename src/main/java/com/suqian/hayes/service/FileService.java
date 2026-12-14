package com.suqian.hayes.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.PageUtil;
import com.suqian.hayes.entity.SysFile;
import com.suqian.hayes.mapper.SysFileMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 本地磁盘存储。不引 MinIO / OSS 策略工厂：单人场景一个目录就够，换存储只改这一个类。
 */
@Slf4j
@Service
public class FileService {

    private static final Set<String> ALLOWED_EXT = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "bmp",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "csv", "zip", "rar", "7z");

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final SysFileMapper fileMapper;
    private final Path root;

    public FileService(SysFileMapper fileMapper, @Value("${hayes-admin.upload-dir:./uploads}") String uploadDir) {
        this.fileMapper = fileMapper;
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public SysFile upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("文件为空");
        }
        String origin = file.getOriginalFilename() == null ? "unnamed" : file.getOriginalFilename();
        origin = origin.replace("\\", "/");
        origin = origin.substring(origin.lastIndexOf('/') + 1);

        String ext = "";
        int dot = origin.lastIndexOf('.');
        if (dot >= 0 && dot < origin.length() - 1) {
            ext = origin.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException("不允许的文件类型：" + (ext.isEmpty() ? "无扩展名" : ext));
        }

        String month = LocalDate.now().format(MONTH);
        String storeName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = root.resolve(month);
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(storeName).toFile());
        } catch (IOException e) {
            log.error("写文件失败 dir={}", dir, e);
            throw new BizException(500, "写文件失败：" + e.getMessage());
        }

        SysFile row = new SysFile();
        row.setOriginName(origin.length() > 255 ? origin.substring(0, 255) : origin);
        row.setStoreName(storeName);
        row.setExt(ext);
        row.setSize(file.getSize());
        row.setContentType(file.getContentType());
        row.setPath(month + "/" + storeName);
        fileMapper.insert(row);
        return row;
    }

    public Page<SysFile> page(Long page, Long size, String originName) {
        var wrapper = Wrappers.<SysFile>lambdaQuery()
                .like(originName != null && !originName.isBlank(), SysFile::getOriginName, originName)
                .orderByDesc(SysFile::getId);
        return fileMapper.selectPage(PageUtil.of(page, size), wrapper);
    }

    /** 解析磁盘路径，带目录穿越防护 */
    public Path resolve(Long id) {
        SysFile row = fileMapper.selectById(id);
        if (row == null) {
            throw new BizException(404, "文件不存在：" + id);
        }
        Path target = root.resolve(row.getPath()).normalize();
        if (!target.startsWith(root)) {
            throw new BizException(400, "非法文件路径");
        }
        if (!Files.exists(target)) {
            throw new BizException(404, "磁盘上已无该文件：" + row.getOriginName());
        }
        return target;
    }

    public SysFile requireExists(Long id) {
        SysFile row = fileMapper.selectById(id);
        if (row == null) {
            throw new BizException(404, "文件不存在：" + id);
        }
        return row;
    }

    @Transactional
    public void delete(Long id) {
        SysFile row = requireExists(id);
        fileMapper.deleteById(id);
        try {
            Path target = root.resolve(row.getPath()).normalize();
            if (target.startsWith(root)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException e) {
            log.warn("删除磁盘文件失败（记录已删）: {}", e.getMessage());
        }
    }
}
