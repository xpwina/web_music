package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.entity.Banner;
import com.music.player.exception.BusinessException;
import com.music.player.mapper.BannerMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/banners")
public class AdminBannerController extends BaseAdminCrudController<Banner> {

    private static final Logger log = LoggerFactory.getLogger(AdminBannerController.class);

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private final String storageRoot;
    private final String publicPath;

    public AdminBannerController(BannerMapper mapper,
                                 @Value("${music.storage.root:./storage}") String storageRoot,
                                 @Value("${music.storage.public-path:/files}") String publicPath) {
        super(mapper);
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    @Override
    protected List<String> searchFields() {
        return Collections.singletonList("link");
    }

    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException(400, "图片大小不能超过 5MB");
        }
        String extension = resolveImageExtension(file);
        if (extension == null) {
            throw new BusinessException(400, "仅支持 jpg、png、gif、webp 图片");
        }
        try {
            Path directory = storageRoot().resolve("banners");
            Files.createDirectories(directory);
            String fileName = "banner-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = directory.resolve(fileName).normalize();
            if (!target.startsWith(directory)) {
                throw new BusinessException(400, "文件名不合法");
            }
            file.transferTo(target.toFile());
            return Result.ok(joinPublicPath("banners", fileName));
        } catch (IOException ex) {
            log.error("轮播图片保存失败", ex);
            throw new BusinessException(500, "图片保存失败");
        }
    }

    private String resolveImageExtension(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null) {
            String type = contentType.toLowerCase();
            if ("image/jpeg".equals(type) || "image/jpg".equals(type)) {
                return "jpg";
            }
            if ("image/png".equals(type)) {
                return "png";
            }
            if ("image/gif".equals(type)) {
                return "gif";
            }
            if ("image/webp".equals(type)) {
                return "webp";
            }
            if (type.startsWith("image/")) {
                return null;
            }
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null) {
            int dotIndex = originalFilename.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < originalFilename.length() - 1) {
                String extension = originalFilename.substring(dotIndex + 1).toLowerCase();
                if ("jpeg".equals(extension)) {
                    return "jpg";
                }
                if ("jpg".equals(extension) || "png".equals(extension)
                        || "gif".equals(extension) || "webp".equals(extension)) {
                    return extension;
                }
            }
        }
        return null;
    }

    private Path storageRoot() {
        return Paths.get(storageRoot).toAbsolutePath().normalize();
    }

    private String normalizePublicPath() {
        String base = publicPath.startsWith("/") ? publicPath : "/" + publicPath;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private String joinPublicPath(String directory, String fileName) {
        return normalizePublicPath() + "/" + directory + "/" + fileName;
    }
}
