package com.thinkkit.common.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.thinkkit.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.lang.management.ManagementFactory;

/**
 * 系统配置控制器
 *
 * <p>提供系统配置查询接口。</p>
 **/
@Tag(name = "系统配置", description = "系统配置查询接口")
@RestController
@RequestMapping("/public")
@RequiredArgsConstructor
public class SystemController {
}
