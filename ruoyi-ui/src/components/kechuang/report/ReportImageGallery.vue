<script setup>
const props = defineProps(["images"]);
function previewList() {
  return props.images.map((item) => item.url);
}
</script>

<template>
  <div v-if="images.length" class="report-gallery" data-test="report-gallery">
    <el-image
      v-for="(item, index) in images"
      :key="item.url"
      class="report-gallery__thumb"
      :src="item.url"
      :alt="item.name"
      :preview-src-list="previewList()"
      :initial-index="index"
      fit="cover"
      loading="lazy"
      preview-teleported
      :data-test="`report-gallery-image-${index}`"
    />
  </div>
</template>

<style scoped>
.report-gallery {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 8px;
}

.report-gallery__thumb {
  width: 100%;
  height: 108px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 4px;
  cursor: zoom-in;
  background: var(--el-fill-color-light);
}
</style>
