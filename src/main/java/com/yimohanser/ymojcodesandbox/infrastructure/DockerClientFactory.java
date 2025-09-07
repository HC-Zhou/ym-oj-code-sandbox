package com.yimohanser.ymojcodesandbox.infrastructure;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientImpl;
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient;
import com.github.dockerjava.transport.DockerHttpClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;

/**
 * Docker客户端工厂类
 *
 * @author huacong
 * @date 2025-09-06
 */
@Slf4j
@Component
public class DockerClientFactory {

    private final DockerClient dockerClient;

    /**
     * 构造方法：初始化Docker客户端
     * 使用默认Unix Socket连接本地Docker守护进程。
     */
    public DockerClientFactory() {
        try {
            DefaultDockerClientConfig config = DefaultDockerClientConfig.createDefaultConfigBuilder()
                    .withDockerHost("unix:///var/run/docker.sock")
                    .build();

            DockerHttpClient httpClient = new ApacheDockerHttpClient.Builder()
                    .dockerHost(URI.create(String.valueOf(config.getDockerHost())))
                    .build();

            this.dockerClient = DockerClientImpl.getInstance(config, httpClient);
        } catch (Exception e) {
            throw new RuntimeException("无法初始化 Docker 客户端", e);
        }
    }

    /**
     * 获取Docker客户端实例
     *
     * @return DockerClient 实例
     */
    public DockerClient getClient() {
        return dockerClient;
    }
}