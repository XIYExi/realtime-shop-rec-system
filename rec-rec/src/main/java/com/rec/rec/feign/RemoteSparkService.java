package com.rec.rec.feign;

import com.rec.common.core.R;
import com.rec.common.dto.ComputeRequestDTO;
import com.rec.common.dto.ComputeResultDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Spark推荐服务Feign客户端
 * 调用rec-spark微服务的推荐计算接口
 */
@FeignClient(name = "rec-spark", contextId = "remoteSparkService")
public interface RemoteSparkService {

    /**
     * 执行完整推荐计算（ALS + 内容推荐）
     */
    @PostMapping("/spark/compute/all")
    R<ComputeResultDTO> computeAll(@RequestBody ComputeRequestDTO request);

    /**
     * 仅执行ALS推荐计算
     */
    @PostMapping("/spark/compute/als")
    R<ComputeResultDTO> computeALS(@RequestBody ComputeRequestDTO request);

    /**
     * 仅执行内容推荐计算
     */
    @PostMapping("/spark/compute/content")
    R<ComputeResultDTO> computeContentBased(@RequestBody ComputeRequestDTO request);

    /**
     * 健康检查
     */
    @GetMapping("/spark/health")
    R<String> health();
}
