import { describe, it, expect } from 'vitest'

import { mount } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import App from '../App.vue'
import HomeView from '../views/HomeView.vue'
import DocView from '../views/DocView.vue'
import QualiaCodeLandingView from '../views/QualiaCodeLandingView.vue'

describe('App', () => {
  it('mounts the tmux shell with top navigation', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', component: HomeView },
        { path: '/product/qualia-code', component: QualiaCodeLandingView },
        { path: '/docs/:docId', component: DocView },
        { path: '/qc/docs/:docId', component: DocView },
      ],
    })
    await router.push('/')
    await router.isReady()

    const wrapper = mount(App, { global: { plugins: [router] } })
    expect(wrapper.text()).toContain('qualia-docs')
    expect(wrapper.text()).toContain('0:首页')
  })
})
