package com.rec.spark.controller;

import com.rec.common.core.R;
import com.rec.common.dto.ComputeRequestDTO;
import com.rec.common.dto.ComputeResultDTO;
import com.rec.spark.service.SparkRecService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * Spark推荐算法控制器
 * 提供推荐计算相关的REST API接口
 */
@Slf4j
@RestController
@RequestMapping("/spark")
@RequiredArgsConstructor
@Tag(name = "Spark推荐算法接口", description = "ALS协同过滤、内容推荐等离线计算服务")
public class SparkRecController {

    private final SparkRecService sparkRecService;

    /**
     * 执行完整的推荐计算（ALS + 内容推荐）
     */
    @Operation(
            summary = "执行完整推荐计算",
            description = "执行ALS协同过滤和内容推荐计算，结果存入MongoDB"
    )
    @PostMapping("/compute/all")
    public R<ComputeResultDTO> computeAll(
            @Parameter(description = "计算参数，不传则使用默认配置")
            @RequestBody(required = false) ComputeRequestDTO request) {
        if (request == null) {
            request = new ComputeRequestDTO();
        }
        log.info("接收到完整推荐计算请求");
        ComputeResultDTO result = sparkRecService.computeAll(request);
        return result.getSuccess() ? R.ok(result) : R.fail(result.getMessage());
    }

    /**
     * 仅执行ALS推荐计算
     */
    @Operation(
            summary = "执行ALS推荐计算",
            description = "仅执行ALS协同过滤算法，生成用户推荐和商品相似度"
    )
    @PostMapping("/compute/als")
    public R<ComputeResultDTO> computeALS(
            @Parameter(description = "计算参数，不传则使用默认配置")
            @RequestBody(required = false) ComputeRequestDTO request) {
        if (request == null) {
            request = new ComputeRequestDTO();
        }
        log.info("接收到ALS推荐计算请求");
        ComputeResultDTO result = sparkRecService.computeALS(request);
        return result.getSuccess() ? R.ok(result) : R.fail(result.getMessage());
    }

    /**
     * 仅执行内容推荐计算
     */
    @Operation(
            summary = "执行内容推荐计算",
            description = "基于商品内容特征计算相似度"
    )
    @PostMapping("/compute/content")
    public R<ComputeResultDTO> computeContentBased(
            @Parameter(description = "计算参数，不传则使用默认配置")
            @RequestBody(required = false) ComputeRequestDTO request) {
        if (request == null) {
            request = new ComputeRequestDTO();
        }
        log.info("接收到内容推荐计算请求");
        ComputeResultDTO result = sparkRecService.computeContentBased(request);
        return result.getSuccess() ? R.ok(result) : R.fail(result.getMessage());
    }

    /**
     * 健康检查接口
     */
    @Operation(
            summary = "健康检查",
            description = "检查Spark服务是否正常运行"
    )
    @GetMapping("/health")
    public R<String> health() {
        return R.ok("Spark推荐服务运行正常");
    }
}
