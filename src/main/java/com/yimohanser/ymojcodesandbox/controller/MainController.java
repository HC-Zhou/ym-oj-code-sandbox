package com.yimohanser.ymojcodesandbox.controller;

import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ymojcodesandbox.service.CodeSandboxService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * @author huacong
 */
@RestController("/")
public class MainController {

    @Value("${codesandbox.header}")
    private String AUTH_REQUEST_HEADER;

    @Value("${codesandbox.secret}")
    private String AUTH_REQUEST_SECRET;

    @Resource
    private CodeSandboxService codeSandboxService;

    /**
     * 执行代码
     */
    @PostMapping("/executeCode")
    public ExecuteCodeResponse executeCode(@RequestBody ExecuteCodeRequest executeCodeRequest,
                                           HttpServletRequest request,
                                           HttpServletResponse response) {
        // 基本认证
        String authHeader = request.getHeader(AUTH_REQUEST_HEADER);
        if (!AUTH_REQUEST_SECRET.equals(authHeader)) {
            response.setStatus(403);
            return null;
        }

        if (executeCodeRequest == null) {
            throw new RuntimeException("请求参数为空");
        }

        return codeSandboxService.executeCodeByLanguage(executeCodeRequest);
    }
}