package com.music.player.controller;

import com.music.player.entity.SystemHelp;
import com.music.player.mapper.SystemHelpMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 后台帮助内容管理接口。
 */
@RestController
@RequestMapping("/api/admin/help")
public class AdminSystemHelpController extends BaseAdminCrudController<SystemHelp> {

    public AdminSystemHelpController(SystemHelpMapper systemHelpMapper) {
        super(systemHelpMapper);
    }

    @Override
    protected List<String> searchFields() {
        return Collections.singletonList("content");
    }
}
