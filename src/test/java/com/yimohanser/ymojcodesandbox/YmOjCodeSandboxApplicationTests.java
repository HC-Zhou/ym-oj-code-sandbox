package com.yimohanser.ymojcodesandbox;

import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.lang.Assert;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ymojcodesandbox.service.CodeSandboxService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;

/**
 * 沙箱多语言执行测试
 */
@Slf4j
@SpringBootTest
class YmOjCodeSandboxApplicationTests {

    @Resource
    private CodeSandboxService codeSandboxService;

    @Test
    void testJavaCodeSandbox() {
        String code = ResourceUtil.readUtf8Str("testCode/simple/Main.java");
        List<String> inputList = Arrays.asList("1 3", "5 2", "-1 -5");
        // 假设你的 Java 程序对每组输入输出最大值
        List<String> expectedOutput = Arrays.asList("3", "5", "-1"); // 注意：Java 输出带换行

        ExecuteCodeRequest request = ExecuteCodeRequest.builder()
                .code(code)
                .language("java")
                .inputList(inputList)
                .build();

        ExecuteCodeResponse response = codeSandboxService.executeCodeByLanguage(request);
        System.out.println("Java Response: " + response);

        // ✅ 判断输出是否匹配
        Assert.isTrue(response.getOutputList().size() == expectedOutput.size(),
                "Java 输出数量不匹配");

        for (int i = 0; i < expectedOutput.size(); i++) {
            Assert.isTrue(expectedOutput.get(i).equals(response.getOutputList().get(i)),
                    "Java 第 " + (i + 1) + " 个输出不匹配，期望: " + expectedOutput.get(i) +
                            "，实际: " + response.getOutputList().get(i));
        }
        log.info("✅ Java 测试通过！");
    }

    @Test
    void testCppCodeSandbox() {
        String code = ResourceUtil.readUtf8Str("testCode/simple/main.cpp");
        List<String> inputList = Arrays.asList("10 20", "100 50", "0 -1");
        List<String> expectedOutput = Arrays.asList("20", "100", "0");

        ExecuteCodeRequest request = ExecuteCodeRequest.builder()
                .code(code)
                .language("cpp")
                .inputList(inputList)
                .build();

        ExecuteCodeResponse response = codeSandboxService.executeCodeByLanguage(request);
        System.out.println("C++ Response: " + response);

        Assert.isTrue(response.getOutputList().size() == expectedOutput.size(),
                "C++ 输出数量不匹配");

        for (int i = 0; i < expectedOutput.size(); i++) {
            Assert.isTrue(expectedOutput.get(i).equals(response.getOutputList().get(i)),
                    "C++ 第 " + (i + 1) + " 个输出不匹配");
        }
        log.info("✅ C++ 测试通过！");
    }

    @Test
    void testGoCodeSandbox() {
        String code = ResourceUtil.readUtf8Str("testCode/simple/main.go");
        List<String> inputList = Arrays.asList("7 9", "100 200", "-10 5");
        List<String> expectedOutput = Arrays.asList("9", "200", "5");

        ExecuteCodeRequest request = ExecuteCodeRequest.builder()
                .code(code)
                .language("go")
                .inputList(inputList)
                .build();

        ExecuteCodeResponse response = codeSandboxService.executeCodeByLanguage(request);
        System.out.println("Go Response: " + response);

        Assert.isTrue(response.getOutputList().size() == expectedOutput.size(),
                "Go 输出数量不匹配");

        for (int i = 0; i < expectedOutput.size(); i++) {
            Assert.isTrue(expectedOutput.get(i).equals(response.getOutputList().get(i)),
                    "Go 第 " + (i + 1) + " 个输出不匹配");
        }
        log.info("✅ Go 测试通过！");
    }
}