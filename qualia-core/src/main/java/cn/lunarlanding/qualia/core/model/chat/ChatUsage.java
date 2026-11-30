package cn.lunarlanding.qualia.core.model.chat;

/**
 * 使用量统计类
 */
public class ChatUsage {

    private Integer promptTokens;
    private Integer completionTokens;
    private Integer totalTokens;
    /** 前缀缓存命中的 prompt tokens（prompt_tokens_details.cached_tokens / prompt_cache_hit_tokens） */
    private Integer cachedTokens;

    public ChatUsage() {}

    public ChatUsage(Integer promptTokens, Integer completionTokens, Integer totalTokens) {
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
        this.totalTokens = totalTokens;
    }

    public Integer getPromptTokens() {
        return promptTokens;
    }

    public void setPromptTokens(Integer promptTokens) {
        this.promptTokens = promptTokens;
    }

    public Integer getCompletionTokens() {
        return completionTokens;
    }

    public void setCompletionTokens(Integer completionTokens) {
        this.completionTokens = completionTokens;
    }

    public Integer getTotalTokens() {
        return totalTokens;
    }

    public void setTotalTokens(Integer totalTokens) {
        this.totalTokens = totalTokens;
    }

    public Integer getCachedTokens() {
        return cachedTokens;
    }

    public void setCachedTokens(Integer cachedTokens) {
        this.cachedTokens = cachedTokens;
    }
}
