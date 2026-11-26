<script setup lang="ts">
  import { computed, type PropType } from 'vue'
  import { ElRow, ElCol, ElCard, ElSkeleton } from 'element-plus'
  import CountTo from '@/components/CountTo/index.vue'
  import type { DashboardStats } from '@/api/dashboard/analysis/types'

  const prefixCls = 'v-panel'

  const props = defineProps({
    stats: {
      type: Object as PropType<DashboardStats | null>,
      default: null
    },
    loading: {
      type: Boolean,
      default: false
    }
  })

  const cards = computed(() => [
    {
      key: 'users',
      label: '用户总数',
      icon: 'mdi:account-group',
      value: props.stats?.userCount ?? 0,
      colorClass: 'peoples'
    },
    {
      key: 'songs',
      label: '歌曲总数',
      icon: 'mdi:music-note',
      value: props.stats?.songCount ?? 0,
      colorClass: 'message'
    },
    {
      key: 'songLists',
      label: '歌单总数',
      icon: 'mdi:playlist-music',
      value: props.stats?.songListCount ?? 0,
      colorClass: 'money'
    },
    {
      key: 'feedbacks',
      label: '待处理反馈',
      icon: 'mdi:message-alert-outline',
      value: props.stats?.pendingFeedbackCount ?? 0,
      colorClass: 'shopping'
    }
  ])
</script>

<template>
  <ElRow :gutter="20" justify="space-between" :class="prefixCls">
    <ElCol
      v-for="card in cards"
      :key="card.key"
      :xl="6"
      :lg="6"
      :md="12"
      :sm="12"
      :xs="24"
    >
      <ElCard shadow="hover" class="mb-20px">
        <ElSkeleton :loading="loading" animated :rows="2">
          <template #default>
            <div :class="`${prefixCls}__item flex justify-between`">
              <div>
                <div
                  :class="`${prefixCls}__item--icon ${prefixCls}__item--${card.colorClass} p-16px inline-block rounded-6px`"
                >
                  <Icon :icon="card.icon" :size="40" />
                </div>
              </div>
              <div class="flex flex-col justify-between">
                <div :class="`${prefixCls}__item--text text-16px text-gray-500 text-right`">
                  {{ card.label }}
                </div>
                <CountTo
                  class="text-20px font-700 text-right"
                  :start-val="0"
                  :end-val="card.value"
                  :duration="2600"
                />
              </div>
            </div>
          </template>
        </ElSkeleton>
      </ElCard>
    </ElCol>
  </ElRow>
</template>

<style lang="less" scoped>
  @prefix-cls: v-panel;

  .@{prefix-cls} {
    &__item {
      &--peoples {
        color: #40c9c6;
      }

      &--message {
        color: #36a3f7;
      }

      &--money {
        color: #f4516c;
      }

      &--shopping {
        color: #34bfa3;
      }

      &:hover {
        :deep(.v-icon) {
          color: #fff !important;
        }
        .@{prefix-cls}__item--icon {
          transition: all 0.38s ease-out;
        }
        .@{prefix-cls}__item--peoples {
          background: #40c9c6;
        }
        .@{prefix-cls}__item--message {
          background: #36a3f7;
        }
        .@{prefix-cls}__item--money {
          background: #f4516c;
        }
        .@{prefix-cls}__item--shopping {
          background: #34bfa3;
        }
      }
    }
  }
</style>
