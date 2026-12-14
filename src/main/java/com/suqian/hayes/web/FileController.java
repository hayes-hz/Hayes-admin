package com.suqian.hayes.web;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.suqian.hayes.common.BizException;
import com.suqian.hayes.common.Log;
import com.suqian.hayes.common.R;
import com.suqian.hayes.entity.SysFile;
import com.suqian.hayes.service.FileService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/sys/file")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @Log(module = "文件管理", action = "上传")
    @SaCheckPermission("sys:file:upload")
    @PostMapping("/upload")
    public R<SysFile> upload(@RequestParam("file") MultipartFile file) {
        return R.ok(fileService.upload(file));
    }

    @SaCheckPermission("sys:file:list")
    @GetMapping("/page")
    public R<Map<String, Object>> page(@RequestParam(required = false) Long page,
                                       @RequestParam(required = false) Long size,
                                       @RequestParam(required = false) String originName) {
        var result = fileService.page(page, size, originName);
        return R.page(result.getTotal(), result.getRecords());
    }

    /** 登录即可下载，避免每加一个附件都要配一条权限 */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) throws IOException {
        SysFile row = fileService.requireExists(id);
        Path path = fileService.resolve(id);
        String encoded = URLEncoder.encode(row.getOriginName(), StandardCharsets.UTF_8).replace("+", "%20");

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (row.getContentType() != null) {
            try {
                mediaType = MediaType.parseMediaType(row.getContentType());
            } catch (Exception ignored) {
                // 元数据里的 content-type 不可解析时回落 octet-stream
            }
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=" + encoded)
                .contentType(mediaType)
                .contentLength(Files.size(path))
                .body(new FileSystemResource(path));
    }

    @Log(module = "文件管理", action = "删除")
    @SaCheckPermission("sys:file:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        fileService.delete(id);
        return R.ok();
    }
}
