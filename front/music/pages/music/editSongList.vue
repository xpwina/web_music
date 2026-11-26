<template>
	<view class="edit-page" :class="{ 'nut-theme-dark': themeStore.isDark }" :style="themeStore.themeVars">
		<nut-navbar fixed safe-area-inset-top title="编辑歌单" left-show @click-back="back">
			<template #right>
				<text class="nav-done" @click="back">完成</text>
			</template>
		</nut-navbar>

		<view class="card">
			<view class="cover-box" @click="chooseCover">
				<image
					v-if="detail.photo"
					class="cover"
					:src="coverUrl(detail.photo)"
					mode="aspectFill"
				></image>
				<view v-else class="cover cover-empty">
					<nut-icon name="photograph" size="26px"></nut-icon>
				</view>
				<view class="cover-tip">
					<text class="cover-tip-text">{{ uploading ? '上传中...' : '更换封面' }}</text>
				</view>
			</view>

			<view class="info">
				<view class="title-row" @click="openTitleDialog">
					<text class="list-name">{{ detail.name || '未命名歌单' }}</text>
					<nut-icon name="edit" size="14px"></nut-icon>
				</view>
				<text class="list-count">{{ songs.length }} 首歌曲</text>

				<view class="privacy-row">
					<text class="privacy-label">公开歌单</text>
					<nut-switch :model-value="detail.isPrivate === 0" @change="onPrivacyChange" />
				</view>
				<text class="privacy-hint">{{ detail.isPrivate === 0 ? '所有人都可以看到这个歌单' : '仅自己可见' }}</text>
			</view>
		</view>

		<view class="section-head">
			<text class="section-title">歌曲列表</text>
			<view class="add-entry" @click="openAddPopup">
				<nut-icon name="plus" size="14px"></nut-icon>
				<text class="add-entry-text">添加歌曲</text>
			</view>
		</view>

		<view class="song-card">
			<view v-for="song in songs" :key="song.id" class="song-row">
				<SmallMusicItemVue
					class="song-main"
					:item="song"
					:showRight="false"
					:clickable="false"
				></SmallMusicItemVue>
				<nut-icon name="del" size="18px" custom-color="#ee0a24" @click="removeSong(song)"></nut-icon>
			</view>
			<nut-empty v-if="songs.length === 0" description="还没有歌曲，点击右上角添加"></nut-empty>
		</view>

		<view class="danger-zone">
			<nut-button type="danger" plain style="width: 100%; height: 44px;" @click="deleteList">
				删除歌单
			</nut-button>
		</view>

		<EditDialog
			v-model="titleDialog"
			title="修改歌单名称"
			:initial-value="detail.name"
			placeholder="请输入歌单名称"
			:maxlength="100"
			@confirm="updateTitle"
		></EditDialog>

		<nut-popup
			v-model:visible="addVisible"
			position="bottom"
			round
			:style="{ backgroundColor: 'var(--app-card-bg, #ffffff)' }"
		>
			<view class="add-popup">
				<view class="add-popup-head">
					<text class="add-popup-title">添加歌曲</text>
					<text class="add-popup-cancel" @click="addVisible = false">取消</text>
				</view>
				<nut-searchbar
					v-model="keyword"
					placeholder="搜索歌曲或歌手，回车搜索"
					@search="doSearch"
					@clear="doSearch"
				></nut-searchbar>
				<scroll-view scroll-y="true" style="height: 320px;">
					<nut-checkbox-group v-model="chosenIds">
						<nut-checkbox
							v-for="song in searchList"
							:key="song.id"
							:label="song.id"
							style="width: 100%; padding: 0 15px; box-sizing: border-box;"
						>
							<SmallMusicItemVue :item="song" :showRight="false" :clickable="false"></SmallMusicItemVue>
						</nut-checkbox>
					</nut-checkbox-group>
					<nut-empty v-if="searchList.length === 0 && !searching" description="没有搜索结果"></nut-empty>
				</scroll-view>
				<view class="add-popup-foot">
					<nut-button
						type="primary"
						style="width: 100%; height: 44px;"
						:disabled="chosenIds.length === 0"
						@click="confirmAdd"
					>
						添加所选歌曲（{{ chosenIds.length }}）
					</nut-button>
				</view>
			</view>
		</nut-popup>

		<AvatarCropper
			v-model="cropVisible"
			:src="cropSrc"
			title="裁剪歌单封面"
			@confirm="onCropConfirm"
		></AvatarCropper>
	</view>
</template>

<script setup>
	import { onLoad } from '@dcloudio/uni-app';
	import { onMounted, ref } from 'vue';
	import EditDialog from '@/components/EditDialog.vue';
	import SmallMusicItemVue from '@/components/SmallMusicItem.vue';
	import AvatarCropper from '@/components/AvatarCropper.vue';
	import { BASE_URL } from '@/api/api';
	import {
		getSongListSongs,
		getNewSongsPage,
		updateMySongList,
		deleteMySongList,
		removeSongsFromMySongList,
		addSongsToMySongList,
		uploadSongListCover,
		searchSongs
	} from '@/api/music';
	import { useAuthStore } from '@/stores/auth';
	import { useThemeStore } from '@/stores/theme';

	const themeStore = useThemeStore();
	const authStore = useAuthStore();

	const listId = ref(0);
	const detail = ref({ name: '', photo: '', isPrivate: 1 });
	const songs = ref([]);
	const uploading = ref(false);
	const cropVisible = ref(false);
	const cropSrc = ref('');

	const titleDialog = ref(false);

	const addVisible = ref(false);
	const keyword = ref('');
	const searching = ref(false);
	const searchList = ref([]);
	const chosenIds = ref([]);

	onLoad((e) => {
		listId.value = Number(e && e.id) || 0;
	});

	onMounted(() => {
		if (!authStore.token) {
			toast('请先登录');
			setTimeout(back, 300);
			return;
		}
		if (!listId.value) {
			toast('歌单不存在');
			setTimeout(back, 300);
			return;
		}
		loadSongs();
	});

	function toast(title) {
		uni.showToast({ title, icon: 'none' });
	}

	function back() {
		if (getCurrentPages().length > 1) {
			uni.navigateBack();
			return;
		}
		uni.reLaunch({ url: '/pages/index/index' });
	}

	function coverUrl(photo) {
		if (!photo) {
			return '';
		}
		return /^https?:\/\//.test(photo) ? photo : BASE_URL + photo;
	}

	async function loadSongs() {
		songs.value = [];
		let page = 1;
		while (page <= 20) {
			const res = await getSongListSongs(listId.value, { page, size: 50 }, authStore.token);
			if (!res || !res.songList) {
				toast('歌单不存在或无权访问');
				setTimeout(back, 300);
				return;
			}
			if (page === 1) {
				detail.value = res.songList;
			}
			const records = res.records || [];
			songs.value = songs.value.concat(records);
			if (page >= (res.pages || 0) || records.length === 0) {
				break;
			}
			page++;
		}
	}

	function openTitleDialog() {
		titleDialog.value = true;
	}

	function updateTitle(name) {
		updateMySongList(listId.value, { name }, authStore.token).then(res => {
			detail.value = { ...detail.value, name: (res && res.name) || name };
			titleDialog.value = false;
			toast('歌单名称已更新');
		}).catch(err => toast(err.message || '修改失败'));
	}

	function onPrivacyChange(value) {
		const isPrivate = value ? 0 : 1;
		updateMySongList(listId.value, { isPrivate }, authStore.token).then(() => {
			detail.value = { ...detail.value, isPrivate };
			toast(isPrivate === 0 ? '已设为公开' : '已设为私密');
		}).catch(err => toast(err.message || '设置失败'));
	}

	function chooseCover() {
		if (uploading.value) {
			return;
		}
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			success: (res) => {
				const filePath = res.tempFilePaths && res.tempFilePaths[0];
				if (!filePath) {
					return;
				}
				cropSrc.value = filePath;
				cropVisible.value = true;
			}
		});
	}

	function onCropConfirm(filePath) {
		uploading.value = true;
		uploadSongListCover(filePath, authStore.token)
			.then(url => updateMySongList(listId.value, { photo: url }, authStore.token).then(() => url))
			.then(url => {
				detail.value = { ...detail.value, photo: url };
				toast('封面已更新');
			})
			.catch(err => toast(err.message || '封面上传失败'))
			.finally(() => {
				uploading.value = false;
			});
	}

	function removeSong(song) {
		uni.showModal({
			title: '移除歌曲',
			content: `确定从歌单中移除《${song.name}》吗？`,
			success: (res) => {
				if (!res.confirm) {
					return;
				}
				removeSongsFromMySongList(listId.value, [song.id], authStore.token).then(() => {
					songs.value = songs.value.filter(item => item.id !== song.id);
					detail.value = { ...detail.value, songCount: songs.value.length };
					toast('已移除');
				}).catch(err => toast(err.message || '移除失败'));
			}
		});
	}

	function deleteList() {
		uni.showModal({
			title: '删除歌单',
			content: '删除后不可恢复，确定删除该歌单吗？',
			confirmColor: '#ee0a24',
			success: (res) => {
				if (!res.confirm) {
					return;
				}
				deleteMySongList(listId.value, authStore.token).then(() => {
					toast('歌单已删除');
					setTimeout(back, 300);
				}).catch(err => toast(err.message || '删除失败'));
			}
		});
	}

	function openAddPopup() {
		addVisible.value = true;
		chosenIds.value = [];
		if (!searchList.value.length) {
			loadDefaultSongs();
		}
	}

	// 未输入关键字时展示新歌推荐，方便直接勾选
	function loadDefaultSongs() {
		searching.value = true;
		getNewSongsPage({ page: 1, size: 30 }).then(res => {
			searchList.value = (res && res.records) || [];
		}).catch(() => {
			searchList.value = [];
		}).finally(() => {
			searching.value = false;
		});
	}

	function doSearch() {
		const text = keyword.value.trim();
		if (!text) {
			loadDefaultSongs();
			return;
		}
		searching.value = true;
		searchSongs(text, { page: 1, size: 30 }).then(res => {
			searchList.value = (res && res.records) || [];
		}).catch(() => {
			searchList.value = [];
		}).finally(() => {
			searching.value = false;
		});
	}

	function confirmAdd() {
		if (!chosenIds.value.length) {
			return;
		}
		addSongsToMySongList(listId.value, chosenIds.value, authStore.token).then(added => {
			addVisible.value = false;
			chosenIds.value = [];
			toast(`已添加 ${added} 首歌曲`);
			return loadSongs();
		}).catch(err => toast(err.message || '添加失败'));
	}
</script>

<style scoped>
	.edit-page {
		min-height: 100vh;
		padding: 12px 15px calc(30px + env(safe-area-inset-bottom, 0px));
		box-sizing: border-box;
		background-color: var(--app-bg, #f7f8fa);
		color: var(--app-text-color, #1a1a1a);
	}

	.nav-done {
		font-size: 15px;
		color: var(--nut-primary-color, #31c27c);
	}

	.card {
		display: flex;
		padding: 16px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.cover-box {
		position: relative;
		width: 96px;
		height: 96px;
		flex-shrink: 0;
		overflow: hidden;
		border-radius: 10px;
		background-color: var(--app-bg, #f7f8fa);
	}

	.cover {
		width: 96px;
		height: 96px;
		display: block;
	}

	.cover-empty {
		display: flex;
		align-items: center;
		justify-content: center;
		color: var(--app-sub-text-color, #808080);
	}

	.cover-tip {
		position: absolute;
		left: 0;
		right: 0;
		bottom: 0;
		height: 22px;
		display: flex;
		align-items: center;
		justify-content: center;
		background-color: rgba(0, 0, 0, 0.45);
	}

	.cover-tip-text {
		font-size: 11px;
		color: #ffffff;
	}

	.info {
		flex: 1;
		min-width: 0;
		margin-left: 14px;
		display: flex;
		flex-direction: column;
	}

	.title-row {
		display: flex;
		align-items: center;
	}

	.list-name {
		max-width: 180px;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		font-size: 17px;
		font-weight: 700;
		margin-right: 6px;
	}

	.list-count {
		margin-top: 6px;
		font-size: 12px;
		color: var(--app-sub-text-color, #808080);
	}

	.privacy-row {
		display: flex;
		align-items: center;
		margin-top: 10px;
	}

	.privacy-label {
		font-size: 13px;
		margin-right: 8px;
	}

	.privacy-hint {
		margin-top: 4px;
		font-size: 11px;
		color: var(--app-sub-text-color, #808080);
	}

	.section-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin: 16px 2px 8px;
	}

	.section-title {
		font-size: 15px;
		font-weight: 700;
	}

	.add-entry {
		display: flex;
		align-items: center;
		padding: 5px 10px;
		border: 1px solid var(--app-border-color, #ebedf0);
		border-radius: 15px;
	}

	.add-entry-text {
		margin-left: 3px;
		font-size: 12px;
		color: var(--app-text-color, #1a1a1a);
	}

	.song-card {
		padding: 4px 12px;
		border-radius: 12px;
		background-color: var(--app-card-bg, #ffffff);
	}

	.song-row {
		display: flex;
		align-items: center;
	}

	.song-main {
		flex: 1;
		min-width: 0;
	}

	.danger-zone {
		margin-top: 20px;
	}

	.add-popup {
		padding-bottom: calc(12px + env(safe-area-inset-bottom));
	}

	.add-popup-head {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		height: 46px;
	}

	.add-popup-title {
		font-size: 16px;
		font-weight: 700;
	}

	.add-popup-cancel {
		position: absolute;
		right: 15px;
		font-size: 14px;
		color: var(--app-sub-text-color, #808080);
	}

	.add-popup-foot {
		padding: 10px 15px 0;
	}
</style>
