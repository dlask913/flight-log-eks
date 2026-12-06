<template>
  <q-select
    v-model="value"
    outlined
    use-input
    fill-input
    hide-selected
    input-debounce="0"
    :options="options"
    option-value="code"
    emit-value
    map-options
    :label="label"
    :aria-label="label"
    :rules="rules"
    lazy-rules
    clearable
    @filter="filterAirports"
  >
    <template #prepend><q-icon :name="icon" size="20px" /></template>
    <template #option="scope">
      <q-item v-bind="scope.itemProps">
        <q-item-section avatar
          ><span class="airport-code">{{ scope.opt.code }}</span></q-item-section
        >
        <q-item-section
          ><q-item-label>{{ scope.opt.city }}</q-item-label
          ><q-item-label caption>{{ scope.opt.name }}</q-item-label></q-item-section
        >
      </q-item>
    </template>
    <template #no-option
      ><q-item
        ><q-item-section class="text-grey-7">일치하는 공항이 없어요.</q-item-section></q-item
      ></template
    >
  </q-select>
</template>
<script setup>
import { ref } from 'vue'
import { airports } from '@/data/flight-catalog'
const value = defineModel({ type: String, default: null })
defineProps({
  label: { type: String, required: true },
  icon: { type: String, required: true },
  rules: { type: Array, default: () => [] },
})
const options = ref(airports)
function filterAirports(search, update) {
  update(() => {
    const term = search.trim().toLowerCase()
    options.value = airports.filter((airport) => airport.label.toLowerCase().includes(term))
  })
}
</script>
