package com.rec.rec.feign;

import com.rec.common.core.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * RemoteLLMService 降级处理
 */
@Slf4j
@Component
public class RemoteLLMServiceFallback implements RemoteLLMService {

    @Override
    public R<String> chat(String question, String prompt) {
        log.error("LLM 服务调用失败，返回默认分数 50");
        return R.ok("50");
    }
}
