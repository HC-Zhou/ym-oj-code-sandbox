package com.yimohanser.ymojcodesandbox.constant;

/**
 * @author huacong
 */
public interface SandBoxConstant {

    /**
     * 全局代码目录名
     */
    String GLOBAL_CODE_DIR_NAME = "tmpCode";

    /**
     * 全局Java类名
     */
    String GLOBAL_JAVA_CLASS_NAME = "Main.java";

    /**
     * 全局C++源文件名
     */
    String GLOBAL_CPP_SOURCE_NAME = "main.cpp";

    /**
     * 全局Go源文件名
     */
    String GLOBAL_GO_SOURCE_NAME = "main.go";

    /**
     * 编译后的可执行文件名（C++/Go）
     */
    String GLOBAL_EXECUTABLE_NAME = "a.out";

    /**
     * 使用的基础镜像 - Java
     */
    String JAVA_DOCKER_IMAGE = "openjdk:8-alpine";

    /**
     * 使用的基础镜像 - C++
     */
    String CPP_DOCKER_IMAGE = "gcc:12.5";

    /**
     * 使用的基础镜像 - Go
     */
    String GO_DOCKER_IMAGE = "golang:1.25-alpine";

    /**
     * 容器内工作目录
     */
    String CONTAINER_WORK_DIR = "/app";

    /**
     * 内存限制 (256MB)
     */
    Long MEMORY_LIMIT = 256 * 1024 * 1024L;

    /**
     * CPU 核数限制
     */
    Long CPU_LIMIT = 1L;

    /**
     * 代码编译超时时间 (ms)
     */
    Long COMPILE_TIMEOUT = 10 * 1000L;

    /**
     * 代码执行超时时间 (ms)
     */
    Long EXEC_TIMEOUT = 5 * 1000L;
}