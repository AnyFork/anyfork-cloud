package com.anyfork.system.jpa.controller;

import com.anyfork.common.core.record.JsonResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/test")
@Tag(name = "测试",description = "测试一下")
public class TestController {

    @Value("${server.port}")
    private int port;

    @GetMapping(value = "/getTest")
    public JsonResult<String> getTest() {
        return JsonResult.success("getTest" + port);
    }

    @Operation(summary = "普通body请求+Param+Header+Path")
    @Parameters({
        @Parameter(name = "id",description = "文件id",in = ParameterIn.PATH),
        @Parameter(name = "token",description = "请求token",required = true,in = ParameterIn.HEADER),
        @Parameter(name = "name",description = "文件名称",required = true,in=ParameterIn.QUERY)
    })
    @PostMapping("/bodyParamHeaderPath/{id}")
    public ResponseEntity<String> bodyParamHeaderPath(@PathVariable("id") String id,@RequestHeader("token") String token, @RequestParam("name")String name){
        return ResponseEntity.ok("OK");
    }
}
