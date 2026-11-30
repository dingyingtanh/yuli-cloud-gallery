<template>
  <a-modal v-model:open="visible" title="批量编辑图片" :footer="false" @cancel="closeModal">
    <a-typography-paragraph type="secondary">将修改已勾选的 {{ props.pictureIds.length }} 张图片</a-typography-paragraph>
    <!-- 表单项 -->
    <a-form layout="vertical" :model="formData" @finish="handleSubmit">
      <a-form-item label="分类" name="category">
        <a-auto-complete
          v-model:value="formData.category"
          :options="categoryOptions"
          placeholder="请输入分类"
          allowClear
        />
      </a-form-item>
      <a-form-item label="标签" name="tags">
        <a-select
          v-model:value="formData.tags"
          :options="tagOptions"
          mode="tags"
          placeholder="请输入标签"
          allowClear
        />
      </a-form-item>
      <a-form-item label="命名规则" name="nameRule">
        <a-input v-model:value="formData.nameRule" placeholder="输入名称前缀，后续图片会依次追加序号" />
      </a-form-item>
      <a-form-item>
        <a-button type="primary" html-type="submit" :loading="saving" :disabled="!props.pictureIds.length">提交</a-button>
      </a-form-item>
    </a-form>
  </a-modal>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { editPictureByBatch, listPictureTagCategory } from '@/services/api/pictureController.ts'

// 定义组件属性类型
interface Props {
  pictureIds: string[]
  spaceId: string
  onSuccess: () => void
}

// 给组件指定初始值
const props = withDefaults(defineProps<Props>(), {})

// 控制弹窗可见性
const visible = ref(false)

// 打开弹窗
const openModal = () => {
  visible.value = true
}

// 关闭弹窗
const closeModal = () => {
  visible.value = false
}

// 暴露函数给父组件
defineExpose({
  openModal,
})

interface SelectOption {
  value: string
  label: string
}

interface BatchEditForm {
  category: string
  tags: string[]
  nameRule: string
}

// 初始化表单数据
const formData = reactive<BatchEditForm>({
  category: '',
  tags: [],
  nameRule: '',
})

const categoryOptions = ref<SelectOption[]>([])
const tagOptions = ref<SelectOption[]>([])

// 获取标签和分类选项
const getTagCategoryOptions = async () => {
  const res = await listPictureTagCategory()
  if (res.data.code === 0 && res.data.data) {
    // 转换成下拉选项组件接受的格式
    tagOptions.value = (res.data.data.tagList ?? []).map((data: string) => {
      return {
        value: data,
        label: data,
      }
    })
    categoryOptions.value = (res.data.data.categoryList ?? []).map((data: string) => {
      return {
        value: data,
        label: data,
      }
    })
  } else {
    message.error('加载选项失败，' + res.data.message)
  }
}

/**
 * 提交表单
 * @param values
 */
const saving = ref(false)
const handleSubmit = async (values: BatchEditForm) => {
  if (saving.value || !props.pictureIds.length) return
  if (!values.category?.trim() && !values.nameRule?.trim() && !values.tags?.length) {
    message.warning('请填写要修改的内容')
    return
  }
  saving.value = true
  try {
    const { data } = await editPictureByBatch({
      pictureIdList: props.pictureIds,
      spaceId: props.spaceId,
      ...values,
    })
    if (data.code !== 0 || !data.data) throw new Error(data.message || '操作失败')
    message.success('已更新选中的图片')
    closeModal()
    props.onSuccess()
  } catch (cause) {
    message.error(cause instanceof Error ? cause.message : '操作失败')
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  getTagCategoryOptions()
})
</script>
