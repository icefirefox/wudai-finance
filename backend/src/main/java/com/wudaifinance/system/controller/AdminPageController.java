package com.wudaifinance.system.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** 后台是单页应用：各页面地址都返回同一个 index.html，由前端路由显示。带点号的静态文件不受影响。 */
@Hidden
@Controller
public class AdminPageController {

    @GetMapping({"/admin", "/admin/", "/admin/{page:[^.]*}"})
    public String index() {
        return "forward:/admin/index.html";
    }
}
