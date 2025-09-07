package com.yimohanser.ymojcodesandbox.sandbox;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.StrUtil;
import com.yimohanser.ymojcodesandbox.CodeSandbox;
import com.yimohanser.ymojcodesandbox.constant.SandBoxConstant;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeResponse;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteMessage;
import com.yimohanser.ymojcodesandbox.model.enums.QuestionSubmitStatusEnum;
import com.yimohanser.ymojcodesandbox.model.dto.judge.JudgeInfo;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * @author huacong
 */
@Slf4j
public abstract class CodeSandboxTemplate implements CodeSandbox {

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        List<String> inputList = executeCodeRequest.getInputList();
        String code = executeCodeRequest.getCode();

        // 1.把用户的代码保存为文件
        File userCodeFile = saveCodeAsFile(code);
        // 2.执行代码
        List<ExecuteMessage> executeMessageList = runFile(userCodeFile, inputList);
        // 3.收集输出结果
        ExecuteCodeResponse outputResponse = getOutputResponse(executeMessageList);
        log.info("执行结果 outputResponse = {}", outputResponse);
        // 4.清理资源
        boolean b = cleanFile(userCodeFile);
        if (!b) {
            log.error("代码清理失败, userCodeFilePath = {}", userCodeFile.getAbsolutePath());
        }
        return outputResponse;
    }

    /**
     * 保存代码为文件
     *
     * @param
     * @return
     */
    public abstract File saveCodeAsFile(String code);

    /**
     * 执行代码
     *
     * @param
     * @return
     */
    public abstract List<ExecuteMessage> runFile(File file, List<String> inputList);

    /**
     * 收集输出结果
     *
     * @param
     * @return
     */
    public ExecuteCodeResponse getOutputResponse(List<ExecuteMessage> executeMessageList) {
        ExecuteCodeResponse executeCodeResponse = ExecuteCodeResponse.builder()
                .outputList(new ArrayList<>())
                .status(QuestionSubmitStatusEnum.SUCCEED.getValue())
                .judgeInfo(new JudgeInfo())
                .build();
        List<String> outputList = new ArrayList<>();
        Long maxTime = 0L;
        Long maxMemory = 0L;
        for (ExecuteMessage executeMessage : executeMessageList) {
            String errorMessage = executeMessage.getErrorMessage();
            if (StrUtil.isNotBlank(errorMessage)) {
                executeCodeResponse.setMessage(errorMessage);
                executeCodeResponse.setStatus(QuestionSubmitStatusEnum.FAILED.getValue());
            }
            String message = executeMessage.getMessage();
            outputList.add(message);
            Long time = executeMessage.getTime();
            if (time != null && time > maxTime) {
                maxTime = time;
            }
            Long memory = executeMessage.getMemory();
            if (memory != null && memory > maxMemory) {
                maxMemory = memory;
            }
        }
        executeCodeResponse.setOutputList(outputList);
        executeCodeResponse.setJudgeInfo(JudgeInfo.builder()
                .time(maxTime)
                .memory(maxMemory)
                .build());
        return executeCodeResponse;
    }

    /**
     * 清理文件
     *
     * @param
     * @return
     */
    public boolean cleanFile(File file) {
        File parentFile = file.getParentFile();
        if (parentFile != null) {
            String path = parentFile.getAbsolutePath();
            boolean b = FileUtil.del(path);
            if (!b) {
                log.error("代码清理失败, path = {}", path);
            }
            return b;
        }
        return true;
    }
}
