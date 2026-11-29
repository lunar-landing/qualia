<script setup lang="ts">
import { computed, ref } from 'vue'
import CodeBlock from '../ui/CodeBlock.vue'
import Icon from '../ui/Icon.vue'
import { forms } from '../../data/content'

const activeId = ref(forms[0].id)
const active = computed(() => forms.find((f) => f.id === activeId.value) ?? forms[0])
</script>

<template>
  <section id="forms" class="pane pane-section forms">
    <span class="pane-label">2:forms</span>
    <div class="forms-pad">
      <div class="forms-head" v-reveal>
        <span class="sec-tag">## FORMS <span>──────────────────</span></span>
        <h2 class="sec-title">CLI / Web / 桌面，三种形态一体</h2>
        <p class="sec-lede">同一份构建产出三种用法，共享同一后端与本地配置——换一种姿势，接着用。</p>
      </div>

      <div class="forms-panel" v-reveal>
        <div class="winbar" role="tablist" aria-label="运行形态">
          <button
            v-for="(form, i) in forms"
            :key="form.id"
            class="win-item"
            :class="{ 'is-active': form.id === activeId }"
            role="tab"
            :aria-selected="form.id === activeId"
            @click="activeId = form.id"
          >
            {{ i }}:{{ form.tab.toLowerCase() }}
          </button>
          <span class="winbar-tail">ssh · attached</span>
        </div>

        <div class="forms-body">
          <Transition name="form-fade" mode="out-in">
            <div :key="active.id" class="forms-grid">
              <div class="forms-info">
                <h3 class="forms-title">{{ active.title }}</h3>
                <p class="forms-desc">{{ active.desc }}</p>
                <ul class="forms-points">
                  <li v-for="point in active.points" :key="point">
                    <Icon name="check" :size="13" />
                    {{ point }}
                  </li>
                </ul>
              </div>
              <div class="forms-code">
                <CodeBlock :code="active.cmd" :label="`~/qualia-code · ${active.win}`" />
              </div>
            </div>
          </Transition>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.forms {
  padding: 44px 34px 40px;
}

.forms-panel {
  margin-top: 30px;
  border: 1px solid var(--line);
}

.winbar-tail {
  margin-left: auto;
  padding: 6px 14px;
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--bar-dim);
  white-space: nowrap;
}

.forms-body {
  background: var(--bg-deep);
  padding: 30px 30px 32px;
}

.forms-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1.15fr);
  gap: 32px;
  align-items: start;
}

.forms-title {
  font-family: var(--font-mono);
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-hi);
}

.forms-desc {
  margin-top: 10px;
  font-size: 13.5px;
  color: var(--ink-dim);
}

.forms-points {
  list-style: none;
  margin: 18px 0 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.forms-points li {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 13px;
  color: var(--ink);
}

.forms-points svg {
  color: var(--green);
  flex: none;
}

.form-fade-enter-active,
.form-fade-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.form-fade-enter-from {
  opacity: 0;
  transform: translateY(6px);
}

.form-fade-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@media (max-width: 820px) {
  .forms {
    padding: 40px 22px 34px;
  }

  .forms-grid {
    grid-template-columns: 1fr;
    gap: 22px;
  }

  .forms-body {
    padding: 24px 18px;
  }

  .winbar-tail {
    display: none;
  }
}
</style>
