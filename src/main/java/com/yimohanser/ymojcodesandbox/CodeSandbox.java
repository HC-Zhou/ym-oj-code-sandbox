package com.yimohanser.ymojcodesandbox;


import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ymojcodesandbox.model.dto.execute.ExecuteCodeResponse;

/**
 * 代码沙箱接口定义
 * @author huacong
 */
public interface CodeSandbox {

    /**
     * 执行代码
     *
     * @param executeCodeRequest
     * @return
     */
    ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest);
}
