package com.yimohanser.ymojcodesandbox.service;

import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ymojcodesandbox.CodeSandbox;
import com.yimohanser.ymojcodesandbox.model.enums.QuestionSubmitLanguageEnum;
import com.yimohanser.ymojcodesandbox.sandbox.CppDockerCodeSandbox;
import com.yimohanser.ymojcodesandbox.sandbox.GoDockerCodeSandbox;
import com.yimohanser.ymojcodesandbox.sandbox.JavaDockerCodeSandbox;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 代码沙箱路由服务：根据语言选择对应沙箱执行
 *
 * @author huacong
 */
@Slf4j
@Service
public class CodeSandboxService {

    private final Map<String, CodeSandbox> sandboxMap = new ConcurrentHashMap<>();

    // 注入所有已注册的沙箱
    @Resource
    private JavaDockerCodeSandbox javaDockerCodeSandbox;

    @Resource
    private CppDockerCodeSandbox cppDockerCodeSandbox;

    @Resource
    private GoDockerCodeSandbox goDockerCodeSandbox;

    @PostConstruct
    public void init() {
        sandboxMap.put(QuestionSubmitLanguageEnum.JAVA.getText(), javaDockerCodeSandbox);
        sandboxMap.put(QuestionSubmitLanguageEnum.CPLUSPLUS.getText(), cppDockerCodeSandbox);
        sandboxMap.put(QuestionSubmitLanguageEnum.GOLANG.getText(), goDockerCodeSandbox);
    }

    /**
     * 根据语言执行代码
     *
     * @param request 执行请求
     * @return 执行结果
     */
    public ExecuteCodeResponse executeCodeByLanguage(ExecuteCodeRequest request) {
        String language = request.getLanguage();
        if (language == null || language.trim().isEmpty()) {
            throw new IllegalArgumentException("语言参数不能为空");
        }

        CodeSandbox sandbox = sandboxMap.get(language.toLowerCase());
        if (sandbox == null) {
            log.error("不支持的语言类型: {}", language);
            throw new UnsupportedOperationException("当前不支持语言: " + language);
        }

        log.info("根据语言 [{}] 路由到沙箱: {}", language, sandbox.getClass().getSimpleName());
        return sandbox.executeCode(request);
    }
}