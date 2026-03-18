package com.rec.rec.feign;

import com.rec.common.core.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 远程 LLM 服务（调用 RAG/LLM 对会议打分）
 * 对接 ruoyi-rag 或其他 LLM 服务
 */
@FeignClient(
        name = "rec-llm-service",
        url = "${rec.llm.url:http://127.0.0.1:8080}",
        fallback = RemoteLLMServiceFallback.class
)
public interface RemoteLLMService {

    /**
     * 调用 LLM 对会议内容进行打分
     *
     * @param question 打分提示词
     * @param prompt   会议内容描述
     * @return LLM 返回的打分结果（msg 字段为分数字符串，0~100）
     */
    @PostMapping("/rag/chat")
    R<String> chat(@RequestParam("question") String question,
                   @RequestParam("prompt") String prompt);
}
