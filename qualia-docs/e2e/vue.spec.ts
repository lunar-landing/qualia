import { test, expect } from '@playwright/test'

// 首页 tmux hero 渲染
test('home renders the tmux hero', async ({ page }) => {
  await page.goto('/')
  await expect(page.locator('h1')).toContainText('Build AI agents')
  await expect(page.locator('.qualia-art')).toBeVisible()
})
