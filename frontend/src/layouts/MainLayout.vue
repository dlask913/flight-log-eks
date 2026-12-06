<template>
  <q-layout view="hHh lpR fFf" class="sky-layout">
    <q-header class="app-header">
      <q-toolbar class="app-toolbar">
        <router-link class="brand" to="/" aria-label="스카이로그 시작 화면">
          <span class="brand-symbol"><q-icon name="flight" size="24px" /></span>
          <span>skylog<span class="brand-dot">.</span></span>
        </router-link>
        <span class="header-description">나의 비행을 모으는 곳</span>
        <q-space />
        <nav class="header-nav" aria-label="주 메뉴">
          <router-link to="/" :class="{ active: route.name === 'welcome' }">시작하기</router-link>
          <router-link to="/records/new" :class="{ active: route.name === 'new-record' }"
            >기록 작성</router-link
          >
        </nav>
        <q-btn
          v-if="travel.guest"
          flat
          no-caps
          class="guest-button"
          to="/"
          aria-label="닉네임 변경"
        >
          <q-avatar size="30px" class="guest-avatar">{{
            travel.guest.nickname.slice(0, 1)
          }}</q-avatar>
          <span class="guest-name">{{ travel.guest.nickname }}</span>
          <q-icon name="expand_more" size="18px" />
        </q-btn>
      </q-toolbar>
    </q-header>
    <q-page-container><router-view /></q-page-container>
    <footer class="app-footer">
      <span><strong>skylog.</strong> Every flight, a little story.</span>
      <span>UI 미리보기 · 입력한 정보는 이 브라우저에만 저장됩니다.</span>
    </footer>
  </q-layout>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { useTravelStore } from '@/stores/travel'
const route = useRoute()
const travel = useTravelStore()
</script>
