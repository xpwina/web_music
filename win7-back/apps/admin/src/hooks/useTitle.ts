import { watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useLocaleStore } from '@/store/modules/locale'
import { useSiteStore } from '@/store/modules/site'

export const useTitle = () => {
  const route = useRoute()
  const localeStore = useLocaleStore()
  const siteStore = useSiteStore()
  const { t } = useI18n()

  watch(
    [() => route.meta.title, () => localeStore.lang, () => siteStore.siteName],
    ([title]) => {
      document.title = title
        ? `${siteStore.displayName} - ${t(title as string)}`
        : siteStore.displayName
    },
    { immediate: true }
  )
}
