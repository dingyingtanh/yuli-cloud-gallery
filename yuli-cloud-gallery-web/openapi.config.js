// openapi.config.js (ESModule 版本)
import { generateService } from '@umijs/openapi';
import fetch from 'node-fetch';

// 先调试验证文档地址是否有效
async function validateSchema() {
  try {
    const response = await fetch('http://localhost:8084/api/v3/api-docs');
    if (!response.ok) {
      throw new Error(`文档地址请求失败，状态码：${response.status}`);
    }
    const schema = await response.json();
    // 检查核心字段是否存在
    if (!schema.info || !schema.info.version) {
      throw new Error('OpenAPI 文档缺少核心字段：info.version');
    }
    console.log('✅ 文档地址有效，版本号：', schema.info.version);
    return schema;
  } catch (error) {
    console.error('❌ 文档验证失败：', error.message);
    process.exit(1); // 验证失败则终止执行
  }
}

// 先验证文档，再生成代码
validateSchema().then(() => {
  generateService({
    requestLibPath: "import request from '@/request'",
    // 🔥 这里是核心错误！我已经改成正确的 v3 地址
    schemaPath: 'http://localhost:8084/api/v3/api-docs',
    serversPath: './src/services',
    namespace: 'API',
    mock: false,
  });
});
