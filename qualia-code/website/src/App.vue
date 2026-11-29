<script setup lang="ts">
import TmuxTopBar from './components/layout/TmuxTopBar.vue'
import TmuxStatusBar from './components/layout/TmuxStatusBar.vue'
import SiteFooter from './components/layout/SiteFooter.vue'
import HeroSection from './components/sections/HeroSection.vue'
import FeaturesSection from './components/sections/FeaturesSection.vue'
import FormsSection from './components/sections/FormsSection.vue'
import PreviewSection from './components/sections/PreviewSection.vue'
import QuickStartSection from './components/sections/QuickStartSection.vue'
import PrivacySection from './components/sections/PrivacySection.vue'
import CtaSection from './components/sections/CtaSection.vue'
</script>

<template>
  <TmuxTopBar />
  <main class="tmux-main">
    <HeroSection />
    <FeaturesSection />
    <FormsSection />
    <PreviewSection />
    <QuickStartSection />
    <PrivacySection />
    <CtaSection />
  </main>
  <SiteFooter />
  <TmuxStatusBar />
</template>
