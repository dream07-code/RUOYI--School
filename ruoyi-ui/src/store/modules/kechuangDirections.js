import { computed, ref } from "vue";
import { defineStore } from "pinia";
import { listDirections } from "@/api/kechuang/modules/directions";
import { toApiError } from "@/api/kechuang/errors";
const useDirectionsStore = defineStore("directions", () => {
  const items = ref([]);
  const loading = ref(false);
  const loaded = ref(false);
  const error = ref(null);
  const options = computed(
    () => items.value.map((d) => ({ value: d.id, label: d.name, code: d.code }))
  );
  const byId = computed(() => new Map(items.value.map((d) => [d.id, d])));
  function nameOf(directionId) {
    if (!directionId) return "\u2014";
    return byId.value.get(directionId)?.name ?? "\u2014";
  }
  function codeOf(directionId) {
    if (!directionId) return null;
    return byId.value.get(directionId)?.code ?? null;
  }
  async function ensureLoaded(force = false) {
    if (loaded.value && !force) return items.value;
    loading.value = true;
    error.value = null;
    try {
      items.value = await listDirections();
      loaded.value = true;
      return items.value;
    } catch (e) {
      const apiError = toApiError(e);
      error.value = apiError.message;
      throw apiError;
    } finally {
      loading.value = false;
    }
  }
  function reset() {
    items.value = [];
    loaded.value = false;
    error.value = null;
  }
  return { items, loading, loaded, error, options, byId, nameOf, codeOf, ensureLoaded, reset };
});
export {
  useDirectionsStore
};
