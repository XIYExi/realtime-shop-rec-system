package com.rec.rec.config;

/**
 * LLM 打分提示词常量
 */
public class Prompt {

    /**
     * 会议质量打分提示词
     * 要求 LLM 综合考量新颖程度、创意性、议题深度，输出 0~100 的纯数字
     */
    public static final String SCORE_PROMPT =
            "现在你需要为当前会议打分，得分请从新颖程度、创意性、议题深度等多方面考量，" +
            "给出一个你认为最合适的分数，得分控制在0~100分之间，" +
            "只需要输出得分数字即可，不需要任何标注，也不需要输出判分理由，" +
            "判分尺度可以大一点，分数尽量不要一样。";

    private Prompt() {}
}
