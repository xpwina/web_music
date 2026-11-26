<script>
	import { useSiteStore } from '@/stores/site'

	export default {
		onLaunch: function() {
			console.log('App Launch')
			useSiteStore().fetchSettings()
		},
		onShow: function() {
			console.log('App Show')
		},
		onHide: function() {
			console.log('App Hide')
		}
	}
</script>

<style>
	@import "./static/iconfont/music_player/iconfont.css";
</style>

<style lang="scss">
	@import "@/uni_modules/nutui-uni/styles/index.scss";

	page {
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	/*每个页面公共css */
</style>
