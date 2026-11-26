/** vite.config.js */
import { defineConfig } from 'vite';
import uni from '@dcloudio/vite-plugin-uni';
import { unovite } from './js_sdk/a-hua-unocss';

export default defineConfig({
    plugins: [
        uni(),
        unovite()
    ]
});
