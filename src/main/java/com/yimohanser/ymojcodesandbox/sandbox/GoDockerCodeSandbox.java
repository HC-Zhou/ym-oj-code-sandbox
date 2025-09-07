package com.yimohanser.ymojcodesandbox.sandbox;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.UUID;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.exception.DockerException;
import com.yimohanser.ymojcodesandbox.constant.SandBoxConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Go 语言 Docker 代码沙箱实现类
 *
 * @author huacong
 * @since 2025-09-06
 */
@Slf4j
@Component
public class GoDockerCodeSandbox extends DockerCodeSandboxTemplate {

    /**
     * 获取 Go 语言对应的 Docker 镜像名
     *
     * @return Go 镜像名称
     */
    @Override
    protected String getLanguageImage() {
        return SandBoxConstant.GO_DOCKER_IMAGE;
    }

    /**
     * 编译 Go 代码逻辑
     *
     * @param containerId  容器 ID
     * @param dockerClient Docker 客户端
     * @return true 表示编译成功，false 表示失败
     * @throws DockerException      Docker API 异常
     * @throws InterruptedException 线程中断异常
     */
    @Override
    protected boolean compileCode(String containerId, DockerClient dockerClient)
            throws DockerException, InterruptedException {
        try {
            // 编译命令：go build -o a.out main.go
            final String[] compileCmd = {
                    "go",
                    "build",
                    "-o",
                    SandBoxConstant.GLOBAL_EXECUTABLE_NAME,
                    SandBoxConstant.GLOBAL_GO_SOURCE_NAME
            };

            final String execId = dockerClient.execCreateCmd(containerId)
                    .withCmd(compileCmd)
                    .withAttachStdout(true)
                    .withAttachStderr(true)
                    .exec()
                    .getId();

            final StringBuilder output = new StringBuilder();
            final StringBuilder error = new StringBuilder();

            dockerClient.execStartCmd(execId)
                    .exec(new com.github.dockerjava.api.async.ResultCallback.Adapter<>() {
                        @Override
                        public void onNext(com.github.dockerjava.api.model.Frame frame) {
                            if (frame.getStreamType() == com.github.dockerjava.api.model.StreamType.STDERR) {
                                error.append(new String(frame.getPayload()));
                            } else {
                                output.append(new String(frame.getPayload()));
                            }
                        }
                    })
                    .awaitCompletion(SandBoxConstant.COMPILE_TIMEOUT, TimeUnit.MILLISECONDS);

            if (!error.toString().isEmpty()) {
                log.warn("Go 编译错误: {}", error);
                return false;
            }

            log.info("Go 代码编译成功");
            return true;

        } catch (Exception e) {
            log.error("Go 编译过程异常", e);
            return false;
        }
    }

    /**
     * 获取执行已编译程序的命令
     *
     * @return 执行命令列表
     */
    @Override
    protected List<String> getExecuteCommand() {
        return Arrays.asList("./" + SandBoxConstant.GLOBAL_EXECUTABLE_NAME);
    }

    @Override
    public File saveCodeAsFile(String code) {
        // 创建一个临时目录
        String codePath = System.getProperty("user.dir") + File.separator + SandBoxConstant.GLOBAL_CODE_DIR_NAME;
        if (!FileUtil.exist(codePath)) {
            FileUtil.mkdir(codePath);
        }
        // 创建一个临时文件(用户代码隔离存放)
        String userCodeParentPath = codePath + File.separator + UUID.randomUUID();
        codePath = userCodeParentPath + File.separator + SandBoxConstant.GLOBAL_GO_SOURCE_NAME;
        return FileUtil.writeString(code, codePath, StandardCharsets.UTF_8);
    }
}