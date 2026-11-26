package com.music.player.controller;

import com.music.player.common.Result;
import com.music.player.dto.FrontUserDetailResponse;
import com.music.player.dto.UpdateProfileRequest;
import com.music.player.entity.AppUser;
import com.music.player.exception.BusinessException;
import com.music.player.service.AppUserService;
import com.music.player.service.FrontUserDetailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * 当前登录用户的个人资料接口。
 */
@RestController
@RequestMapping("/api/user")
public class FrontUserProfileController {

    private static final Logger log = LoggerFactory.getLogger(FrontUserProfileController.class);

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private final AppUserService appUserService;
    private final FrontUserDetailService detailService;
    private final String storageRoot;
    private final String publicPath;

    public FrontUserProfileController(AppUserService appUserService,
                                      FrontUserDetailService detailService,
                                      @Value("${music.storage.root:./storage}") String storageRoot,
                                      @Value("${music.storage.public-path:/files}") String publicPath) {
        this.appUserService = appUserService;
        this.detailService = detailService;
        this.storageRoot = storageRoot;
        this.publicPath = publicPath;
    }

    /**
     * 获取当前登录用户详情，无需传用户 id。
     */
    @GetMapping("/profile")
    public Result<FrontUserDetailResponse> profile(Authentication authentication) {
        AppUser user = currentUser(authentication);
        return Result.ok(detailService.build(user, user));
    }

    /**
     * 修改当前用户资料：昵称、头像、性别、个性签名，字段为空表示不修改。
     */
    @Transactional
    @PutMapping("/profile")
    public Result<FrontUserDetailResponse> update(@Valid @RequestBody UpdateProfileRequest request,
                                                  Authentication authentication) {
        AppUser user = currentUser(authentication);

        if (request.getNickname() != null) {
            String nickname = request.getNickname().trim();
            if (!StringUtils.hasText(nickname)) {
                throw new BusinessException(400, "昵称不能为空");
            }
            AppUser sameNickname = appUserService.getByNickname(nickname);
            if (sameNickname != null && !sameNickname.getId().equals(user.getId())) {
                throw new BusinessException(409, "昵称已存在");
            }
            user.setNickname(nickname);
        }
        if (request.getSex() != null) {
            user.setSex(request.getSex());
        }
        if (request.getSignature() != null) {
            user.setSignature(request.getSignature().trim());
        }
        if (request.getAvatar() != null && StringUtils.hasText(request.getAvatar())) {
            user.setAvatar(request.getAvatar().trim());
        }
        try {
            appUserService.updateById(user);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(409, "昵称已存在");
        }
        return Result.ok(detailService.build(user, user));
    }

    /**
     * 上传用户头像，返回可访问地址。
     */
    @PostMapping("/profile/avatar")
    public Result<String> uploadAvatar(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的头像图片");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException(400, "头像图片不能超过 5MB");
        }
        String extension = resolveImageExtension(file);
        if (extension == null) {
            throw new BusinessException(400, "仅支持 jpg、png、gif、webp 图片");
        }
        try {
            Path directory = storageRoot().resolve("avatars");
            Files.createDirectories(directory);
            String fileName = "avatar-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = directory.resolve(fileName).normalize();
            if (!target.startsWith(directory)) {
                throw new BusinessException(400, "文件名不合法");
            }
            file.transferTo(target.toFile());
            return Result.ok(joinPublicPath("avatars", fileName));
        } catch (IOException ex) {
            log.error("头像保存失败", ex);
            throw new BusinessException(500, "头像保存失败");
        }
    }

    private AppUser currentUser(Authentication authentication) {
        AppUser user = appUserService.getByUsername(authentication.getName());
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user;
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
