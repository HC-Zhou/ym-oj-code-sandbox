package com.yimohanser.ymojcodesandbox.sandbox;

import cn.hutool.core.util.BooleanUtil;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.*;
import com.github.dockerjava.api.exception.DockerException;
import com.github.dockerjava.api.model.*;
import com.yimohanser.ymojcodesandbox.constant.SandBoxConstant;
import com.yimohanser.ymojcodesandbox.infrastructure.DockerClientFactory;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteMessage;
import com.yimohanser.ymojcodesandbox.model.enums.QuestionSubmitStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StopWatch;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Docker 容器代码沙箱通用模板基类
 * <p>
 * 提供容器生命周期管理、资源限制、内存监控、超时控制等通用能力。
 * 子类需实现 {@link #getLanguageImage()}, {@link #compileCode(String, DockerClient)},
 * {@link #getExecuteCommand()} 等语言相关方法。
 * </p>
 *
 * @author huacong
 * @since 2025-09-06
 */
@Slf4j
public abstract class DockerCodeSandboxTemplate extends CodeSandboxTemplate {

    @Resource
    private DockerClientFactory dockerClientFactory;

    /**
     * 获取该语言对应的 Docker 镜像名
     *
     * @return 镜像名称
     */
    protected abstract String getLanguageImage();

    /**
     * 编译代码逻辑（由子类实现）
     *
     * @param containerId  容器 ID
     * @param dockerClient Docker 客户端
     * @return true 表示编译成功，false 表示失败
     * @throws DockerException      Docker API 异常
     * @throws InterruptedException 线程中断异常
     */
    protected abstract boolean compileCode(String containerId, DockerClient dockerClient)
            throws DockerException, InterruptedException;

    /**
     * 获取执行已编译程序的命令（不含输入重定向，由框架处理 stdin）
     *
     * @return 执行命令列表
     */
    protected abstract List<String> getExecuteCommand();

    /**
     * 创建“编译失败”结果对象
     *
     * @return 编译错误信息封装对象
     */
    protected ExecuteMessage createCompileErrorResult() {
        final ExecuteMessage em = new ExecuteMessage();
        em.setErrorMessage("编译失败，请检查代码语法");
        em.setExitValue(QuestionSubmitStatusEnum.FAILED.getValue());
        return em;
    }

    /**
     * 在 Docker 容器中运行用户提交的代码文件
     *
     * @param file      用户代码文件
     * @param inputList 输入测试用例列表
     * @return 执行结果列表
     */
    @Override
    public List<ExecuteMessage> runFile(File file, List<String> inputList) {
        if (file == null || !file.exists()) {
            throw new IllegalArgumentException("代码文件不能为空或不存在");
        }
        if (inputList == null) {
            inputList = Collections.emptyList();
        }

        final String userCodeParentPath = file.getParentFile().getAbsolutePath();
        DockerClient dockerClient = null;
        String containerId = null;
        final List<ExecuteMessage> executeMessageList = new ArrayList<>();

        try {
            dockerClient = dockerClientFactory.getClient();

            // 构建容器安全配置
            final HostConfig hostConfig = buildHostConfig(userCodeParentPath);

            // 创建容器
            final CreateContainerResponse createContainerResponse = dockerClient.createContainerCmd(getLanguageImage())
                    .withHostConfig(hostConfig)
                    .withNetworkDisabled(true)
                    .withAttachStdin(true)
                    .withAttachStdout(true)
                    .withAttachStderr(true)
                    .withTty(true)
                    .withWorkingDir(SandBoxConstant.CONTAINER_WORK_DIR)
                    .exec();

            containerId = createContainerResponse.getId();

            // 启动容器
            dockerClient.startContainerCmd(containerId).exec();

            // 检查容器是否正常运行
            final InspectContainerResponse inspectResponse = dockerClient.inspectContainerCmd(containerId).exec();
            if (BooleanUtil.isFalse(inspectResponse.getState().getRunning())) {
                throw new RuntimeException("容器启动失败，状态: " + inspectResponse.getState().getStatus());
            }
            log.info("容器启动成功，ID: {}", containerId);

            // Step 1: 编译代码
            if (!compileCode(containerId, dockerClient)) {
                return Collections.singletonList(createCompileErrorResult());
            }

            // Step 2: 逐个执行输入用例
            for (String input : inputList) {
                executeMessageList.add(executeCode(containerId, dockerClient, input));
            }

        } catch (DockerException e) {
            log.error("Docker API 调用失败", e);
            throw new RuntimeException("Docker API 错误: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("执行过程被中断", e);
            throw new RuntimeException("执行被中断", e);
        } finally {
            cleanupContainer(dockerClient, containerId);
        }

        return executeMessageList;
    }

    /**
     * 构建容器主机配置
     *
     * @param userCodeParentPath 用户代码所在目录路径
     * @return 容器主机配置对象
     */
    private HostConfig buildHostConfig(String userCodeParentPath) {
        return new HostConfig()
                .withMemory(SandBoxConstant.MEMORY_LIMIT)
                .withMemorySwap(0L)
                .withCpuCount(SandBoxConstant.CPU_LIMIT)
                .withBinds(new Bind(userCodeParentPath,
                        new Volume(SandBoxConstant.CONTAINER_WORK_DIR)))
                .withSecurityOpts(Collections.singletonList("no-new-privileges:true"));
//                .withReadonlyRootfs(true);
    }

    /**
     * 清理容器资源
     *
     * @param dockerClient Docker 客户端
     * @param containerId  容器 ID
     */
    private void cleanupContainer(DockerClient dockerClient, String containerId) {
        if (containerId == null || dockerClient == null) {
            return;
        }
        try {
            dockerClient.stopContainerCmd(containerId).exec();
            dockerClient.removeContainerCmd(containerId).withForce(true).exec();
            log.debug("容器清理完成: {}", containerId);
        } catch (Exception ex) {
            log.warn("容器清理失败 [{}]", containerId, ex);
        }
    }

    /**
     * 执行代码并采集指标
     *
     * @param containerId  容器 ID
     * @param dockerClient Docker 客户端
     * @param input        输入参数
     * @return 执行结果封装对象
     * @throws DockerException      Docker API 异常
     * @throws InterruptedException 线程中断异常
     */
    private ExecuteMessage executeCode(String containerId, DockerClient dockerClient, String input)
            throws DockerException, InterruptedException {
        final StopWatch stopWatch = new StopWatch();
        try {
            final ExecCreateCmdResponse execCreate = dockerClient.execCreateCmd(containerId)
                    .withCmd(getExecuteCommand().toArray(new String[0]))
                    .withAttachStdin(true)
                    .withAttachStdout(true)
                    .withAttachStderr(true)
                    .exec();

            final String execId = execCreate.getId();
            final StringBuilder output = new StringBuilder();
            final StringBuilder error = new StringBuilder();
            final AtomicLong maxMemory = new AtomicLong(0);

            stopWatch.start();

            // 启动内存监控
            final CountDownLatch statsLatch = new CountDownLatch(1);
            final ResultCallback<Statistics> statsCallback = createStatsCallback(maxMemory, statsLatch);
            final ResultCallback<Statistics> statsStream = dockerClient.statsCmd(containerId)
                    .exec(statsCallback);

            // 准备标准输入
            final InputStream stdin = new ByteArrayInputStream((input + "\n").getBytes());

            // 启动程序执行
            final CountDownLatch execLatch = new CountDownLatch(1);
            final ResultCallback<Frame> execCallback = createExecCallback(output, error, execLatch);
            dockerClient.execStartCmd(execId)
                    .withStdIn(stdin)
                    .exec(execCallback);

            final boolean execCompleted = execLatch.await(SandBoxConstant.EXEC_TIMEOUT, TimeUnit.MILLISECONDS);
            if (!execCompleted) {
                throw new RuntimeException("代码执行超时");
            }

            stopWatch.stop();

            // 等待至少一次有效内存采样
            if (!statsLatch.await(1, TimeUnit.SECONDS)) {
                log.warn("未能及时获取内存统计数据，设置默认值");
                if (maxMemory.get() == 0) {
                    // 1MB 默认值
                    maxMemory.set(1024 * 1024L);
                }
            }

            if (statsStream != null) {
                statsStream.close();
            }

            // 构建成功结果
            final ExecuteMessage em = new ExecuteMessage();
            em.setMessage(output.toString().trim());
            em.setErrorMessage(error.toString().trim());
            em.setTime(stopWatch.getLastTaskTimeMillis());
            em.setMemory(maxMemory.get());
            em.setExitValue(0);
            return em;

        } catch (Exception e) {
            log.error("代码执行异常", e);
            final ExecuteMessage em = new ExecuteMessage();
            em.setErrorMessage("执行失败: " + e.getMessage());
            em.setExitValue(-1);
            return em;
        }
    }

    /**
     * 创建内存监控回调
     *
     * @param maxMemory 最大内存使用量记录器
     * @param latch     用于同步等待的计数器
     * @return 统计数据回调对象
     */
    private ResultCallback<Statistics> createStatsCallback(AtomicLong maxMemory, CountDownLatch latch) {
        return new ResultCallback.Adapter<>() {
            @Override
            public void onNext(Statistics statistics) {
                if (statistics.getMemoryStats() != null &&
                        statistics.getMemoryStats().getUsage() != null) {
                    final long currentUsage = statistics.getMemoryStats().getUsage();
                    maxMemory.set(Math.max(maxMemory.get(), currentUsage));
                    latch.countDown();
                }
            }

            @Override
            public void onError(Throwable throwable) {
                latch.countDown();
            }

            @Override
            public void onComplete() {
                latch.countDown();
            }
        };
    }

    /**
     * 创建执行输出回调
     *
     * @param output 输出内容收集器
     * @param error  错误信息收集器
     * @param latch  用于同步等待的计数器
     * @return 执行输出回调对象
     */
    private ResultCallback<Frame> createExecCallback(
            final StringBuilder output,
            final StringBuilder error,
            final CountDownLatch latch) {
        return new ResultCallback.Adapter<>() {
            @Override
            public void onNext(Frame frame) {
                if (frame.getStreamType() == StreamType.STDERR) {
                    error.append(new String(frame.getPayload()));
                } else if (frame.getStreamType() == StreamType.STDOUT) {
                    output.append(new String(frame.getPayload()));
                }
            }

            @Override
            public void onComplete() {
                latch.countDown();
            }

            @Override
            public void onError(Throwable throwable) {
                latch.countDown();
            }
        };
    }
}