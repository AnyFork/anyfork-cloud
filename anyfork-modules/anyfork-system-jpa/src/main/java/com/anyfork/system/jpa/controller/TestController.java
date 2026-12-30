package com.anyfork.system.jpa.controller;

import com.anyfork.common.core.record.JsonResult;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/test")
public class TestController {

    @Value("${server.port}")
    private int port;

    @GetMapping(value = "/getTest")
    public JsonResult<String> getTest() {
        return JsonResult.success("getTest" + port);
    }
}
