<script setup lang="ts">
import Icon from '../ui/Icon.vue'

const items = [
  {
    pane: '5.1:storage',
    icon: 'shield',
    title: '数据不出本机',
    desc: '配置、会话、知识库与技能全部落在 ~/.qualia/code/，纯本地存储，没有云端副本。',
  },
  {
    pane: '5.2:no-account',
    icon: 'globe',
    title: '无账号体系',
    desc: '不注册、不登录、不依赖云端账号服务。唯一的网络请求，是你自己配置的模型 API。',
  },
  {
    pane: '5.3:mit',
    icon: 'book',
    title: 'MIT 开源',
    desc: '源码即文档，全部行为可审计。自托管，就是自己掌控。',
  },
]
</script>

<template>
  <section id="privacy" class="pane pane-section privacy">
    <span class="pane-label">5:local-first</span>
    <div class="privacy-pad">
      <div class="privacy-head" v-reveal>
        <span class="sec-tag">## LOCAL-FIRST <span>──────────────────</span></span>
        <h2 class="sec-title">本地优先，数据不出机器</h2>
        <p class="sec-lede">代码、配置与对话记录是你最私密的东西。Qualia Code 把它们全部留在你的机器上。</p>
      </div>

      <div class="privacy-grid">
        <div v-for="(item, i) in items" :key="item.title" class="sub-pane" v-reveal="i * 70">
          <span class="pane-label">{{ item.pane }}</span>
          <div class="sub-pad">
            <div class="sub-icon">
              <Icon :name="item.icon" :size="20" />
            </div>
            <h3 class="sub-title">{{ item.title }}</h3>
            <p class="sub-desc">{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.privacy {
  padding: 44px 34px 40px;
}

.privacy-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 4px;
  margin-top: 30px;
}

.sub-pane {
  position: relative;
  border: 1px solid var(--line);
  background: var(--bg-deep);
}

.sub-pane .pane-label {
  position: absolute;
  background: var(--line);
}

.sub-pad {
  padding: 44px 24px 26px;
}

.sub-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border: 1px solid var(--line-soft);
  color: var(--green);
}

.sub-title {
  margin-top: 16px;
  font-family: var(--font-mono);
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-hi);
}

.sub-desc {
  margin-top: 9px;
  font-size: 13px;
  color: var(--ink-dim);
}

@media (max-width: 820px) {
  .privacy {
    padding: 40px 22px 34px;
  }

  .privacy-grid {
    grid-template-columns: 1fr;
  }
}
</style>
