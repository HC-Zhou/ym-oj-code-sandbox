package com.yimohanser.ymojcodesandbox.utils;


import cn.hutool.core.date.StopWatch;
import cn.hutool.core.util.StrUtil;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteMessage;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * 进程工具类
 */
@Slf4j
public class ProcessUtils {
    /**
     * 执行进程并获取信息
     *
     * @param runProcess
     * @param operation
     * @return
     */
    public static ExecuteMessage runProcessAndGetMessage(Process runProcess, String operation) {
        ExecuteMessage executeMessage = new ExecuteMessage();

        try {
            StopWatch stopWatch = new StopWatch();
            stopWatch.start();
            int exitValue = runProcess.waitFor();
            executeMessage.setExitValue(exitValue);

            // 读取正常输出流
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(runProcess.getInputStream()));
            List<String> outputStrList = new ArrayList<>();
            String compileOutputLine;
            while ((compileOutputLine = bufferedReader.readLine()) != null) {
                outputStrList.add(compileOutputLine);
            }
            executeMessage.setMessage(StrUtil.join("\n", outputStrList));

            // 如果执行失败，读取错误输出流
            if (exitValue != 0) {
                log.info("{} 执行失败", operation);
                BufferedReader errorBufferedReader = new BufferedReader(new InputStreamReader(runProcess.getErrorStream()));
                List<String> errorOutputStrList = new ArrayList<>();
                String errorOutputLine;
                while ((errorOutputLine = errorBufferedReader.readLine()) != null) {
                    errorOutputStrList.add(errorOutputLine);
                }
                executeMessage.setErrorMessage(StrUtil.join("\n", errorOutputStrList));
            } else {
                log.info("{} 执行成功", operation);
            }

            stopWatch.stop();
            executeMessage.setTime(stopWatch.getLastTaskTimeMillis());
        } catch (Exception e) {
            log.error("{} 执行异常", operation, e);
            executeMessage.setErrorMessage(e.getMessage());
        }
        return executeMessage;
    }
}
