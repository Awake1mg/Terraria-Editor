(() => {
  'use strict';

  // -------------------------------------------------------------------------
  // Catalog and static metadata
  // -------------------------------------------------------------------------

  const CAT = window.TERRARIA_CATALOG || { items: [], prefixes: [], maxItemId: 6195, maxPrefixId: 97 };
  const ITEM_BY_ID = new Map(CAT.items.map((row) => [row[0], { name: row[1], maxStack: row[2] }]));
  const PREFIX_BY_ID = new Map(CAT.prefixes.map((row) => [row[0], row[1]]));
  const MAX_ITEM_ID = CAT.maxItemId || 6195;
  const MAX_PREFIX_ID = CAT.maxPrefixId || 97;
  const SPRITES = window.TERRARIA_SPRITES || {};
  const BUFFS = window.TERRARIA_BUFFS || {};
  const BUFF_IDS = Object.keys(BUFFS).map(Number).filter((id) => Number.isInteger(id) && id > 0).sort((a, b) => a - b);
  const POTION_BUFF_IDS = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16,
    17, 18, 26, 48, 58, 87, 89, 93, 104, 107, 108, 109, 112, 113, 114, 115,
    116, 117, 121, 122, 123, 124, 158];
  // Prefix groups follow the Terraria Wiki modifier tables. All weapon groups
  // are shown on one scrollable page; Magic is presented as 法杖.
  const WEAPON_PREFIX_GROUPS = [
    { label: '武器 - 通用', ids: [36, 37, 38, 39, 40, 41, 53, 54, 55, 56, 57, 59, 60, 61] },
    { label: '武器 - 公共', ids: [42, 43, 44, 45, 46, 47, 48, 49, 50, 51] },
    { label: '武器 - 近战', ids: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 81, 84] },
    { label: '武器 - 远程', ids: [16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 58, 82] },
    { label: '武器 - 召唤', ids: [85, 86, 87, 88, 95, 96, 97, 89, 90, 91, 92, 93, 94] },
    { label: '武器 - 法杖', ids: [26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 52, 83] }
  ];
  const ACCESSORY_PREFIX_GROUPS = [
    { label: '防御', ids: [62, 63, 64, 65], stats: ['防御 +1', '防御 +2', '防御 +3', '防御 +4'] },
    { label: '暴击率', ids: [67, 68], stats: ['暴击率 +2%', '暴击率 +4%'] },
    { label: '伤害', ids: [69, 70, 71, 72], stats: ['伤害 +1%', '伤害 +2%', '伤害 +3%', '伤害 +4%'] },
    { label: '移动速度', ids: [73, 74, 75, 76], stats: ['移动速度 +1%', '移动速度 +2%', '移动速度 +3%', '移动速度 +4%'] },
    { label: '近战速度', ids: [77, 78, 79, 80], stats: ['近战速度 +1%', '近战速度 +2%', '近战速度 +3%', '近战速度 +4%'] },
    { label: '魔力', ids: [66], stats: ['魔力 +20'] }
  ];
  const DIFFICULTIES = [
    { id: 0, name: '经典', en: 'Classic', desc: '死亡后掉落钱币，角色不会丢失' },
    { id: 1, name: '中核', en: 'Mediumcore', desc: '死亡后掉落物品，角色不会丢失' },
    { id: 2, name: '硬核', en: 'Hardcore', desc: '死亡后角色变为幽灵，不可继续游玩' },
    { id: 3, name: '旅行', en: 'Journey', desc: '可使用旅途能力与难度滑块' }
  ];
  const TEAMS = [
    { id: 0, name: '无队伍' },
    { id: 1, name: '红队' },
    { id: 2, name: '绿队' },
    { id: 3, name: '蓝队' },
    { id: 4, name: '黄队' },
    { id: 5, name: '粉队' },
    { id: 6, name: '白队' }
  ];
  const COLOR_META = [
    { key: 'hair', name: '头发' },
    { key: 'skin', name: '皮肤' },
    { key: 'eye', name: '眼睛' },
    { key: 'shirt', name: '上衣' },
    { key: 'undershirt', name: '内衣' },
    { key: 'pants', name: '裤子' },
    { key: 'shoe', name: '鞋子' }
  ];
  const COLOR_ORDER = COLOR_META.map((c) => c.key);
  const TABS = [
    { id: 'overview', name: '概览', image: 'tab_overview.png' },
    { id: 'inventory', name: '背包', image: 'tab_inventory.png' },
    { id: 'equipment', name: '装备', image: 'tab_equipment.png' },
    { id: 'appearance', name: '外观', image: 'tab_appearance.png' },
    { id: 'storage', name: '存储', image: 'tab_storage.png' },
    { id: 'buffs', name: '增益', image: 'tab_buffs.png' },
    { id: 'more', name: '更多', image: 'tab_more.png' }
  ];
  const UPGRADES = [
    { key: 'extraAccessory', title: '恶魔之心', desc: '额外 +1 个饰品栏位', icon: 'heart', itemId: 3335 },
    { key: 'unlockedBiomeTorches', title: '群落火把', desc: '开启对应生物群落的火把效果', icon: 'sparkles', itemId: 5043 },
    { key: 'ateArtisanBread', title: '工匠面包', desc: '已食用 · 永久增益标记', icon: 'leaf', itemId: 5326 },
    { key: 'usedAegisCrystal', title: '埃癸斯水晶', desc: '已使用 · 永久强化标记', icon: 'gem', itemId: 5337 },
    { key: 'usedAegisFruit', title: '埃癸斯果', desc: '已使用 · 永久强化标记', icon: 'gem', itemId: 5338 },
    { key: 'usedArcaneCrystal', title: '奥术水晶', desc: '已使用 · 永久强化标记', icon: 'gem', itemId: 5339 },
    { key: 'usedGalaxyPearl', title: '银河珍珠', desc: '已使用 · 永久强化标记', icon: 'gem', itemId: 5340 },
    { key: 'usedGummyWorm', title: '黏滑虫饵', desc: '已使用 · 永久强化标记', icon: 'gem', itemId: 5341 },
    { key: 'usedAmbrosia', title: '仙馔密酒', desc: '已使用 · 永久强化标记', icon: 'gem', itemId: 5342 },
    { key: 'downedDD2', title: '撒旦军队', desc: '已击败任意难度的事件', icon: 'sword', itemId: 3828 },
    { key: 'superCartUnlocked', title: '超级矿车', desc: '启用超级矿车能力', icon: 'bolt', itemId: 5289 }
  ];
  const FLAG_KEYS = UPGRADES.map((u) => u.key);
  const POWERS = [
    { id: 0, name: '时间冻结', desc: '冻结当前的昼夜时间', icon: 'clock', itemId: 3064, type: 'bool' },
    { id: 5, name: '上帝模式', desc: '在旅行模式中不会受到伤害', icon: 'shield', itemId: 1613, type: 'bool' },
    { id: 8, name: '时间流速', desc: '调整昼夜流逝的快慢（0.0 – 1.0）', icon: 'sun', itemId: 3099, type: 'float' },
    { id: 9, name: '冻结降雨', desc: '锁定当前的降雨状态', icon: 'cloud', itemId: 1244, type: 'bool' },
    { id: 10, name: '冻结风力', desc: '锁定当前的风力状态', icon: 'wind', itemId: 4075, type: 'bool' },
    { id: 11, name: '扩大放置范围', desc: '增加物块与家具的放置距离', icon: 'move', itemId: 3061, type: 'bool' },
    { id: 12, name: '难度', desc: '调整旅行模式的难度系数（0.0 – 1.0）', icon: 'sword', itemId: 757, type: 'float' },
    { id: 13, name: '冻结群落蔓延', desc: '阻止腐化、猩红与神圣之地蔓延', icon: 'leaf', itemId: 779, type: 'bool' },
    { id: 14, name: '生成速率', desc: '调整敌怪的生成频率（0.0 – 1.0）', icon: 'eye', itemId: 300, type: 'float' }
  ];
  const BANKS = [
    { key: 'bank1', name: '猪猪存钱罐', icon: 'coins', itemId: 87 },
    { key: 'bank2', name: '保险箱', icon: 'lock', itemId: 346 },
    { key: 'bank3', name: '守护者熔炉', icon: 'flame', itemId: 3813 },
    { key: 'bank4', name: '虚空袋', icon: 'archive', itemId: 4131 }
  ];
  const MISC_EQUIP_LABELS = ['宠物', '照明宠物', '矿车', '坐骑', '抓钩'];
  const MISC_DYE_LABELS = ['宠物染料', '照明宠物染料', '矿车染料', '坐骑染料', '抓钩染料'];
  const INVENTORY_TABS = {
    main: { name: '主背包', start: 0, end: 50 },
    coins: { name: '钱币', start: 50, end: 54 },
    ammo: { name: '弹药', start: 54, end: 58 }
  };

  // -------------------------------------------------------------------------
  // Icons (all inline, no external fonts / images / CDN)
  // -------------------------------------------------------------------------

  const ICONS = {
    folder: '<path d="M3.5 7.5A2.5 2.5 0 0 1 6 5h3l2 2.2h7A2.5 2.5 0 0 1 20.5 9.7v7.8A2.5 2.5 0 0 1 18 20H6a2.5 2.5 0 0 1-2.5-2.5z"/>',
    save: '<path d="M5 3.5h11l3 3v12A2.5 2.5 0 0 1 16.5 21h-11A2.5 2.5 0 0 1 3 18.5v-13A2 2 0 0 1 5 3.5z"/><path d="M7.5 3.5v5h8v-5M7 21v-7.5h10V21"/>',
    undo: '<path d="M8.5 7 4 11.5 8.5 16"/><path d="M4.5 11.5h9.3a5.2 5.2 0 0 1 0 10.4H11"/>',
    sparkles: '<path d="m12 3 1.7 4.8L18.5 9.5l-4.8 1.7L12 16l-1.7-4.8L5.5 9.5l4.8-1.7z"/><path d="m19 15 .8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8zM5 15l.6 1.5L7 17l-1.4.5L5 19l-.6-1.5L3 17l1.4-.5z"/>',
    heart: '<path d="M20.8 5.8a5.1 5.1 0 0 0-7.2 0L12 7.4l-1.6-1.6a5.1 5.1 0 0 0-7.2 7.2L12 21l8.8-8a5.1 5.1 0 0 0 0-7.2z"/>',
    drop: '<path d="M12 3.2c3 4.5 6.6 7.5 6.6 11.5A6.6 6.6 0 0 1 5.4 14.7c0-4 3.6-7 6.6-11.5z"/>',
    clock: '<circle cx="12" cy="12" r="8.6"/><path d="M12 7v5.3l3.5 2.2"/>',
    shield: '<path d="M12 3 4.5 6v5.6c0 4.7 3 8 7.5 9.9 4.5-1.9 7.5-5.2 7.5-9.9V6z"/><path d="m8.7 12 2.2 2.2 4.4-4.5"/>',
    bag: '<path d="M4 10a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v10a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2z" /> <path d="M8 10h8" /> <path d="M8 18h8" /> <path d="M8 22v-6a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v6" /> <path d="M9 6V4a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2" />',
    vest: '<path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z" />',
    palette: '<path d="M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z" /> <circle cx="13.5" cy="6.5" r=".5" fill="currentColor" /> <circle cx="17.5" cy="10.5" r=".5" fill="currentColor" /> <circle cx="6.5" cy="12.5" r=".5" fill="currentColor" /> <circle cx="8.5" cy="7.5" r=".5" fill="currentColor" />',
    archive: '<rect width="20" height="5" x="2" y="3" rx="1" /> <path d="M4 8v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8" /> <path d="M10 12h4" />',
    flask: '<path d="M14 2v6a2 2 0 0 0 .245.96l5.51 10.08A2 2 0 0 1 18 22H6a2 2 0 0 1-1.755-2.96l5.51-10.08A2 2 0 0 0 10 8V2" /> <path d="M6.453 15h11.094" /> <path d="M8.5 2h7" />',
    grid: '<path d="M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8" /> <path d="M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />',
    sliders: '<path d="M4 7h7M15 7h5M4 17h2M10 17h10"/><circle cx="13" cy="7" r="2.2"/><circle cx="8" cy="17" r="2.2"/>',
    more: '<circle cx="12" cy="12" r="1" /> <circle cx="19" cy="12" r="1" /> <circle cx="5" cy="12" r="1" />',
    star: '<path d="m12 3.3 2.7 5.5 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    x: '<path d="m6 6 12 12M18 6 6 18"/>',
    search: '<circle cx="10.8" cy="10.8" r="6.6"/><path d="m16 16 4.5 4.5"/>',
    edit: '<path d="m4 20 4.3-1 10.6-10.6a2.1 2.1 0 0 0-3-3L5.3 16z"/><path d="m14.5 6.8 3 3"/>',
    trash: '<path d="M4.5 7h15M9 7V4.5h6V7M6.5 7l.9 12.5h9.2L17.5 7M10 10.5v6M14 10.5v6"/>',
    info: '<circle cx="12" cy="12" r="8.7"/><path d="M12 10.8v5.3M12 7.7v.2"/>',
    file: '<path d="M6 3.5h8l4 4v13H6z"/><path d="M14 3.5v4h4M9 12h6M9 15.5h6"/>',
    lock: '<rect x="5" y="10" width="14" height="10.5" rx="2.4"/><path d="M8.2 10V7.4a3.8 3.8 0 0 1 7.6 0V10"/>',
    alert: '<path d="M12 3.5 21 19.5H3z"/><path d="M12 9v4.5M12 16.7v.2"/>',
    coins: '<ellipse cx="12" cy="6.4" rx="7" ry="3"/><path d="M5 6.4v5c0 1.7 3.1 3 7 3s7-1.3 7-3v-5M5 11.4v5c0 1.7 3.1 3 7 3s7-1.3 7-3v-5"/>',
    user: '<circle cx="12" cy="8.2" r="3.7"/><path d="M4.8 20c.5-3.7 3.1-5.8 7.2-5.8s6.7 2.1 7.2 5.8"/>',
    arrowRight: '<path d="M5 12h14M13 6l6 6-6 6"/>',
    chevronRight: '<path d="m9 5.5 6.5 6.5L9 18.5"/>',
    check: '<path d="m5 12.5 4.4 4.4L19 6.8"/>',
    leaf: '<path d="M20 4c-9 0-15 3.2-15 10.2 0 1.5.4 2.8 1.1 3.8C8 15.2 11.3 12 17 10c-4.8 3-8.6 6.3-10.2 10H4"/><path d="M20 4c0 6-1.8 13-8 16"/>',
    bolt: '<path d="m13.2 2.8-8 10.4h5.7L9.6 21.2l8-11h-5.5z"/>',
    sword: '<path d="M20.5 3.5 14 4l-7.8 7.8 2.7 2.7L16 6.8M8.5 11.5 4 16l4 4 4.5-4.5M4 20l3.5-3.5"/>',
    gem: '<path d="m6 4 12 0 4 5-10 12L2 9z"/><path d="M2.5 9h19M8.3 4 12 21l3.7-17"/>',
    flame: '<path d="M12.5 3c.3 4.2-4.4 5.3-4.4 10a4.7 4.7 0 0 0 9.4.2c0-2.5-1.4-4-2-5.5-.3 1.6-1 2.6-1.9 3.2.6-3-.1-5.9-1.1-7.9z"/>',
    sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2.5v2.2M12 19.3v2.2M2.5 12h2.2M19.3 12h2.2M5.3 5.3l1.6 1.6M17.1 17.1l1.6 1.6M18.7 5.3l-1.6 1.6M6.9 17.1l-1.6 1.6"/>',
    cloud: '<path d="M7.3 18.5h10a4.2 4.2 0 0 0 .7-8.3 6 6 0 0 0-11.4 1.3 3.6 3.6 0 0 0 .7 7z"/><path d="M8.5 21.2h.1M12 21.2h.1M15.5 21.2h.1"/>',
    wind: '<path d="M3 8h10.5a2.8 2.8 0 1 0-2.7-3.5M3 12h16a2.4 2.4 0 1 1-2.3 3M3 16h6.5a2.1 2.1 0 1 1-2 2.8"/>',
    move: '<path d="M12 3v18M3 12h18M12 3 9.3 5.7M12 3l2.7 2.7M12 21l-2.7-2.7M12 21l2.7-2.7M3 12l2.7-2.7M3 12l2.7 2.7M21 12l-2.7-2.7M21 12l-2.7 2.7"/>',
    eye: '<path d="M2.5 12s3.4-6.3 9.5-6.3S21.5 12 21.5 12 18.1 18.3 12 18.3 2.5 12 2.5 12z"/><circle cx="12" cy="12" r="2.8"/>',
    settings: '<path d="M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915" /> <circle cx="12" cy="12" r="3" />',
    refresh: '<path d="M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8" /> <path d="M21 3v5h-5" /> <path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16" /> <path d="M8 16H3v5" />',
    arrowLeft: '<path d="M20 12H4M10.5 5.5 4 12l6.5 6.5"/>',
    book: '<path d="M4 5.5c2.8-.8 5.4-.4 8 1.2 2.6-1.6 5.2-2 8-1.2v13c-2.8-.8-5.4-.4-8 1.2-2.6-1.6-5.2-2-8-1.2z"/><path d="M12 6.7v13"/>',
    contrast: '<circle cx="12" cy="12" r="8.7"/><path d="M12 3.3v17.4A8.7 8.7 0 0 0 12 3.3z" fill="currentColor" stroke="none"/>',
    wrench: '<path d="M14.5 6.2a4.3 4.3 0 0 0-5.8 5.6L3.7 16.8l3.5 3.5 5-5a4.3 4.3 0 0 0 5.6-5.8l-2.6 2.6-2.8-.7-.7-2.8z"/>',
    github: '<path fill="currentColor" stroke="none" d="M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"/>',
    help: '<circle cx="12" cy="12" r="8.7"/><path d="M9.7 9.2a2.4 2.4 0 1 1 3.5 2.1c-.8.4-1.2 1-1.2 1.9M12 16.7v.2"/>'
  };

  function icon(name, extraClass = '') {
    const path = ICONS[name] || ICONS.info;
    return `<svg class="${extraClass}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${path}</svg>`;
  }

  function brandMark() {
    return `<span class="brand-mark" aria-hidden="true"><svg viewBox="0 0 32 32" fill="currentColor"><path d="M14 18h4v11h-4zM9 6h14v3H9zM5 9h22v4H5zM7 13h18v4H7zM11 17h10v3H11z" opacity=".92"/><path d="M13 4h2v3h-2zM17 4h2v3h-2z" opacity=".55"/><path d="M22 21h2v2h-2zM25 18h2v2h-2zM6 22h2v2H6z" opacity=".5"/><path d="m15.5 8 1.4 2.7 2.9.4-2.1 2 .5 3-2.7-1.5-2.7 1.5.5-3-2.1-2 2.9-.4z" fill="#0d281d"/></svg></span>`;
  }

  function hexFromRgb(rgb) {
    const part = (value) => Math.max(0, Math.min(255, Number(value) || 0)).toString(16).padStart(2, '0');
    return `#${part(rgb[0])}${part(rgb[1])}${part(rgb[2])}`;
  }
  function rgbFromHex(value) {
    const match = /^#?([0-9a-f]{6})$/i.exec(String(value || '').trim());
    if (!match) return null;
    const n = parseInt(match[1], 16);
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  }
  // -------------------------------------------------------------------------
  // Formatting helpers
  // -------------------------------------------------------------------------

  function esc(value) {
    return String(value == null ? '' : value).replace(/[&<>"']/g, (c) => (
      { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
    ));
  }
  function itemInfo(id) {
    return ITEM_BY_ID.get(Number(id)) || { name: `未收录的物品 #${id}`, maxStack: 9999 };
  }
  function spriteUrl(id) {
    const relative = SPRITES[String(Number(id))] || '';
    return relative ? 'https://appassets.local/' + relative : '';
  }
  function spriteImg(id, className = 'item-sprite') {
    const url = spriteUrl(id);
    if (!url) return '';
    return `<img class="${className}" src="${esc(url)}" alt="" draggable="false" loading="lazy" onerror="this.remove()">`;
  }
  function itemName(id) { return itemInfo(id).name; }
  function prefixName(id) {
    return Number(id) === 0 ? '无' : (PREFIX_BY_ID.get(Number(id)) || '未收录修饰词');
  }
  function prefixDisplayName(id) {
    const n = Number(id);
    if (n === 0) return '无修饰词';
    if (n === 84) return '传奇（泰拉瑞亚）';
    return prefixName(n);
  }
  function buffInfo(id) { return BUFFS[String(Number(id))] || null; }
  function buffName(id) {
    const info = buffInfo(id);
    return info ? info.name : `增益 #${id}`;
  }
  function buffIconHtml(id, className = '') {
    const n = Number(id);
    if (!Number.isInteger(n) || n <= 0 || !buffInfo(n)) return '';
    return `<img class="${className}" src="https://appassets.local/buff_${n}.png" alt="" draggable="false" loading="lazy" onerror="this.remove()">`;
  }
  function buffPreviewHtml(id) {
    const n = Number(id);
    if (n === 0) return '<b>空槽位</b><span>ID 为 0 时会清空此槽位。</span>';
    const info = buffInfo(n);
    if (!info) return `<b>未收录的增益 #${n}</b><span>仍会按这个 ID 保存；常用药水增益请使用上方快捷选择。</span>`;
    return `<b>${esc(info.name)} <small>#${n}</small></b><span>${esc(info.desc || '无描述')}</span>`;
  }
  function potionBuffOptions(selected) {
    const cur = Number(selected);
    const options = ['<option value="">选择常见药水增益…</option>'];
    for (const id of POTION_BUFF_IDS) {
      const info = buffInfo(id);
      if (!info) continue;
      options.push(`<option value="${id}" ${cur === id ? 'selected' : ''}>${esc(info.name)}（#${id}）</option>`);
    }
    return options.join('');
  }
  function difficultyOf(id) {
    return DIFFICULTIES.find((d) => d.id === Number(id)) || { id, name: `未知难度 ${id}`, en: '', desc: '' };
  }
  function teamOf(id) {
    return TEAMS.find((t) => t.id === Number(id)) || { id, name: `队伍 ${id}` };
  }
  function formatPlayTime(ticks) {
    let seconds = Math.floor(Number(ticks) / 1e7);
    if (!Number.isFinite(seconds) || seconds < 0) seconds = 0;
    const h = Math.floor(seconds / 3600), m = Math.floor((seconds % 3600) / 60), s = seconds % 60;
    if (h > 0) return `${h} 小时 ${m} 分`;
    if (m > 0) return `${m} 分 ${s} 秒`;
    return `${s} 秒`;
  }
  function compactPlayTime(ticks) {
    const seconds = Number(ticks) / 1e7;
    const h = Math.floor(seconds / 3600), m = Math.floor((seconds % 3600) / 60);
    if (h > 0) return `${h}h ${m}m`;
    return `${m}m ${Math.floor(seconds % 60)}s`;
  }
  function formatDuration(ticks) {
    const total = Math.max(0, Math.round(Number(ticks) / 60));
    const h = Math.floor(total / 3600), m = Math.floor((total % 3600) / 60), s = total % 60;
    if (h > 0) return `${h} 小时 ${m} 分`;
    if (m > 0) return `${m} 分 ${s} 秒`;
    return `${s} 秒`;
  }
  function trimNumber(value, decimals = 2) {
    if (!Number.isFinite(value)) return '0';
    return String(Number(value.toFixed(decimals)));
  }
  function getPower(id) {
    return state.player.journeyPowers.find((p) => Number(p.id) === Number(id));
  }
  function powerVisual(id) {
    const entry = getPower(id);
    const meta = POWERS.find((p) => p.id === id);
    if (entry) return entry.float ? Number(entry.value) : Boolean(entry.enabled);
    return meta && meta.type === 'float' ? 0.5 : false;
  }
  function powerBadgeText(meta) {
    const value = powerVisual(meta.id);
    if (meta.type === 'bool') return value ? '已开启' : '未开启';
    return Number(value).toFixed(2);
  }

  // -------------------------------------------------------------------------
  // App state
  // -------------------------------------------------------------------------

  let state = { loaded: false };
  let screen = 'home'; // home | settings | editor
  let onboardingStep = 0;
  let onboardingChecks = [false, false, false, false];
  let onboardingMode = '';
  let onboardingModeSwitch = false;
  const ONBOARDING_RULES = [
    '我不会在一棵树上吊死，遇到当前设备不支持某授权模式时不会死活赖在那一个不能用的模式上',
    '我是一个拥有阅读能力的正常人，会阅读屏幕上的每个文字和每条提示，不会无视任何提示',
    '我会正确地提问题，在提问的时候自己提供当前设备信息，操作录屏等信息，而不是把别人当作算命先生然后来一句“怎么办”',
    '我拥有自我学习能力，能通过互联网搜索我所不知道的新事物，并通过网络快速获得答案而不是花上几十分钟去群里问还问不出答案'
  ];
  let pendingSingleOpen = false;
  let prefixPicker = null; // nested modifier picker: { category, currentId }
  let activeTab = 'overview';
  let invSub = 'main';
  let equipSub = 'loadout-0';
  let bankSub = 'bank1';
  let modalState = null;
  let confirmState = null;
  let pendingNotice = null;
  let toastTimer = null;

  function hasNative() { return typeof window.TerrariaNative !== 'undefined'; }
  function nativeCall(method, ...args) {
    if (!hasNative()) return { ok: false, error: '请在 Android 应用内打开编辑器。' };
    try {
      const raw = window.TerrariaNative[method](...args);
      return typeof raw === 'string' && raw ? JSON.parse(raw) : { ok: true };
    } catch (error) {
      return { ok: false, error: error && error.message ? error.message : '原生接口调用失败' };
    }
  }

  function toast(message, type = 'success') {
    const root = document.getElementById('toast-root');
    if (!root) return;
    if (toastTimer) clearTimeout(toastTimer);
    root.innerHTML = `<div class="toast ${type === 'error' ? 'error' : ''}">${esc(message)}</div>`;
    toastTimer = setTimeout(() => {
      const node = root.firstElementChild;
      if (node) {
        node.classList.add('out');
        setTimeout(() => { if (root.firstElementChild === node) root.innerHTML = ''; }, 220);
      }
    }, type === 'error' ? 4200 : 2900);
  }

  function applyUpdate(op, payload, message, options = {}) {
    const response = nativeCall('update', op, JSON.stringify(payload));
    if (!response || !response.ok) {
      toast((response && response.error) || '修改失败，请检查输入。', 'error');
      return false;
    }
    state = response.state;
    if (options.closeModal) {
      modalState = null;
      confirmState = null;
    }
    render();
    if (message) toast(message);
    return true;
  }

  function askConfirm(title, text, okLabel, callback, danger = false) {
    confirmState = { title, text, okLabel: okLabel || '继续', callback, danger };
    renderModal();
  }
  function closeModal() {
    closePrefixPicker();
    modalState = null;
    confirmState = null;
    renderModal();
  }

  // -------------------------------------------------------------------------
  // Top bar + layout
  // -------------------------------------------------------------------------

  function applyTheme() {
    const effective = state.settings && state.settings.effectiveTheme
      ? state.settings.effectiveTheme : 'dark';
    document.documentElement.dataset.theme = effective;
  }

  function applyResponsiveLayout() {
    const width = Math.round(window.innerWidth || document.documentElement.clientWidth || 0);
    const mode = width <= 480 ? 'phone' : width <= 860 ? 'tablet' : 'wide';
    document.documentElement.dataset.layout = mode;
    document.documentElement.dataset.viewportWidth = String(width);
  }

  function renderEditorTopbar() {
    const meta = state.meta || {};
    const dirty = !!meta.dirty;
    return `<div class="editor-topbar">
      <button class="round-btn" data-action="leave-editor" aria-label="返回存档列表">${icon('arrowLeft')}</button>
      <div class="editor-heading"><span class="editor-name">${esc((state.player && state.player.name) || '')}</span><span class="editor-file">${dirty ? '未保存修改 · ' : ''}${esc(meta.fileName || 'player.plr')}</span></div>
      <div class="editor-actions">
        ${dirty ? `<button class="round-btn" data-action="reset-unsaved" title="撤销未保存修改" aria-label="撤销未保存修改">${icon('undo')}</button>` : ''}
        <button class="btn btn-ghost btn-sm" data-action="save-as">另存为</button>
        <button class="btn btn-primary btn-sm" data-action="overwrite-save"><img class="save-floppy-icon" src="https://appassets.local/save_floppy.png" alt="" draggable="false">保存</button>
      </div>
    </div>`;
  }

  function renderEditorSummary() {
    const p = state.player;
    const mode = difficultyOf(p.difficulty);
    return `<div class="editor-summary">
      <div class="editor-summary-meta">
        <span class="badge mode">${esc(mode.name)}模式</span>
      </div>
      <div class="editor-summary-actions">
        <button class="btn btn-ghost btn-sm" data-action="preset" data-preset="heal">${spriteImg(499, 'page-item-icon') || icon('heart')}回满状态</button>
        <button class="btn btn-ghost btn-sm" data-action="preset" data-preset="unlockAll">${spriteImg(327, 'page-item-icon') || icon('sparkles')}全部开启</button>
      </div>
    </div>`;
  }

  function renderVitalsButtons() {
    const p = state.player;
    return `<button type="button" class="summary-vital hp" data-action="edit-vitals" title="编辑当前与最大生命">${spriteImg(29, 'vital-item-sprite') || icon('heart')}生命 <b>${p.stats.life}</b> / ${p.stats.lifeMax}</button>
      <button type="button" class="summary-vital mp" data-action="edit-vitals" title="编辑当前与最大魔力">${spriteImg(109, 'vital-item-sprite') || icon('drop')}魔力 <b>${p.stats.mana}</b> / ${p.stats.manaMax}</button>`;
  }

  function submitIdentityFromDom() {
    const nameEl = document.getElementById('id-name');
    if (!nameEl) return;
    const name = String(nameEl.value || '').trim();
    if (!name) {
      toast('玩家名不能为空。', 'error');
      nameEl.value = state.player.name;
      return;
    }
    const selected = document.querySelector('#identity-form input[name="difficulty"]:checked');
    const difficulty = selected ? Number(selected.value) : Number(state.player.difficulty);
    const teamEl = document.getElementById('id-team');
    const team = teamEl ? Number(teamEl.value) : Number(state.player.team);
    if (!Number.isInteger(difficulty) || !Number.isInteger(team)) return;
    if (name === state.player.name && difficulty === Number(state.player.difficulty)
      && team === Number(state.player.team)) return;
    applyUpdate('identity', { name, difficulty, team }, '身份已更新');
  }

  function renderEditorMain() {
    return `${renderTabs()}
    <section class="page" aria-live="off">${renderPage()}</section>`;
  }

  function renderSaveRow(entry) {
    if (entry.valid) {
      return `<button class="save-row" data-action="open-save" data-key="${esc(entry.key)}">
        <span class="save-row-icon valid guide-avatar"><img class="save-guide-image" src="https://appassets.local/guide_placeholder.png" alt="" draggable="false"></span>
        <span class="save-row-copy"><span class="save-row-title">${esc(entry.playerName || entry.name)}</span><span class="save-row-sub">${esc(difficultyOf(entry.difficulty).name)}　${esc(entry.name)}</span></span>
        <span class="save-row-chevron">${icon('chevronRight')}</span>
      </button>`;
    }
    return `<button class="save-row invalid" data-action="open-save" data-key="${esc(entry.key)}" title="${esc(entry.reason || '无效的存档文件')}">
      <span class="save-row-icon invalid">${icon('alert')}</span>
      <span class="save-row-copy"><span class="save-row-title">无效的存档文件</span><span class="save-row-sub">${esc(entry.name)}</span></span>
    </button>`;
  }

  function renderHome() {
    const home = state.home || { scanned: false, entries: [], pathLabel: '', backend: '', reason: '' };
    const settings = state.settings || {};
    const entries = home.entries || [];
    const label = home.pathLabel || settings.gameDir || 'Android/data/com.and.games505.Terraria';
    const body = entries.length
      ? `<div class="save-list">${entries.map(renderSaveRow).join('')}</div>`
      : `<div class="empty-home">
          <div class="empty-home-icon">${icon('alert')}</div>
          <h2>${home.scanned === false ? '正在查找存档…' : '未找到可编辑文件'}</h2>
          ${home.scanned === false ? '' : `<button class="empty-analyze" data-action="explain-empty">分析原因</button>`}
        </div>`;
    return `<div class="home-page ${entries.length ? 'has-files' : 'is-empty'}">
      <div class="home-titlebar">
        <h1 class="home-title">Terraria Editor</h1>
        <span class="flex-spacer"></span>
        <button class="round-btn" data-action="refresh-files" aria-label="刷新存档列表" title="刷新存档列表">${icon('refresh')}</button>
        <button class="round-btn" data-action="open-settings" aria-label="设置" title="设置">${icon('settings')}</button>
      </div>
      <div class="home-path">${esc(label)}</div>
      ${body}
    </div>`;
  }

  function onboardingFooter(backAction, nextAction, nextLabel, nextDisabled) {
    return `<div class="onboarding-footer">
      ${backAction ? `<button type="button" class="onboarding-back" data-action="${backAction}">后退</button>` : '<span></span>'}
      <button type="button" class="onboarding-btn ${nextDisabled ? '' : 'primary'}" data-action="${nextAction}" ${nextDisabled ? 'disabled' : ''}>${nextLabel}</button>
    </div>`;
  }

  function onboardingAuthOptions() {
    const settings = state.settings || {};
    const auth = settings.authModes || {};
    const shizuku = settings.shizuku || {};
    return [
      { value: 'saf-data', nativeMode: 'manual', title: '存储访问框架（Data 文件夹）', desc: '使用 SAF 一次性授权所有应用目录的读写权限', enabled: auth.safDataFolder === true },
      { value: 'saf-single', nativeMode: 'manual', title: '存储访问框架（单个文件夹）', desc: '使用 SAF 选择性授权单个应用目录的存储权限', enabled: auth.safSingleFolder === true },
      { value: 'shizuku', nativeMode: 'shizuku', title: 'Shizuku（实验性）', desc: '通过 Shizuku 读写文件', enabled: !!(shizuku.installed && shizuku.binderAlive) },
      { value: 'root', nativeMode: 'root', title: 'Root', desc: '通过 Root 读写文件', enabled: false }
    ];
  }

  function renderOnboarding() {
    if (onboardingStep === 0) {
      const allChecked = onboardingChecks.every(Boolean);
      return `<section class="onboarding-page" data-onboarding-step="0">
        <h1 class="onboarding-title">存储权限向导</h1>
        <p class="onboarding-lead">接下来，你将被引导授予应用存储权限，你应该根据自己的情况选择相应的选项，但在此之前你得确认你已符合以下要求</p>
        <div class="onboarding-checks">
          ${ONBOARDING_RULES.map((rule, index) => `<label class="onboarding-check-row">
            <input type="checkbox" class="onboarding-check" data-index="${index}" ${onboardingChecks[index] ? 'checked' : ''}>
            <span class="onboarding-box" aria-hidden="true"></span>
            <span class="onboarding-rule">${esc(rule)}</span>
          </label>`).join('')}
        </div>
        ${onboardingFooter('', 'onboarding-start', '开始', !allChecked)}
      </section>`;
    }

    if (onboardingStep === 1) {
      return `<section class="onboarding-page" data-onboarding-step="1">
        <h1 class="onboarding-title">选择存储卷</h1>
        <p class="onboarding-lead">选择存档文件所在的卷</p>
        <div class="onboarding-options">
          <button type="button" class="onboarding-option selected" data-action="onboarding-select-volume" data-value="internal">
            <span class="onboarding-radio" aria-hidden="true"></span>
            <span class="onboarding-option-copy"><span class="onboarding-option-title">内部存储设备</span><span class="onboarding-option-sub">/storage/emulated/0</span></span>
          </button>
        </div>
        ${onboardingFooter('onboarding-back', 'onboarding-next', '下一步', false)}
      </section>`;
    }

    const modes = onboardingAuthOptions();
    const hasUnavailable = modes.some((mode) => !mode.enabled);
    const chosenEnabled = modes.some((mode) => mode.enabled && mode.value === onboardingMode);
    return `<section class="onboarding-page" data-onboarding-step="2">
      <h1 class="onboarding-title">选择读写模式</h1>
      <p class="onboarding-lead">请选择授予应用存储权限的方法</p>
      ${hasUnavailable ? `<div class="onboarding-banner">${icon('alert')}<span>已显示当前设备不支持的授权模式</span></div>` : ''}
      <div class="onboarding-options auth-modes">
        ${modes.map((mode) => `<button type="button" class="onboarding-option auth-mode ${mode.enabled ? '' : 'unavailable '}${onboardingMode === mode.value && mode.enabled ? 'selected' : ''}" data-action="onboarding-select-mode" data-value="${mode.value}" data-enabled="${mode.enabled ? 'true' : 'false'}" ${mode.enabled ? '' : 'disabled'}>
          ${mode.enabled ? '<span class="onboarding-radio" aria-hidden="true"></span>' : `<span class="onboarding-warning" aria-hidden="true">${icon('alert')}</span>`}
          <span class="onboarding-option-copy">
            ${mode.enabled ? '' : '<span class="onboarding-unavailable">不可用</span>'}
            <span class="onboarding-option-title">${esc(mode.title)}</span>
            <span class="onboarding-option-sub">${esc(mode.desc)}</span>
          </span>
        </button>`).join('')}
      </div>
      ${onboardingFooter('onboarding-back', 'onboarding-finish', '下一步', !chosenEnabled)}
    </section>`;
  }

  function settingRow(key, iconName, title, value, subtitle = '') {
    return `<button class="settings-row" data-action="open-setting" data-key="${key}">
      <span class="settings-row-icon">${icon(iconName)}</span>
      <span class="settings-row-copy"><span class="settings-row-title">${esc(title)}</span><span class="settings-row-value">${esc(value)}</span>${subtitle ? `<span class="settings-row-sub">${esc(subtitle)}</span>` : ''}</span>
      <span class="settings-row-chevron">${icon('chevronRight')}</span>
    </button>`;
  }

  function renderSettings() {
    const s = state.settings || {};
    const sh = s.shizuku || {};
    const useLabel = s.useMode === 'manualOnly' ? '仅手动确认' : '自动模式';
    const rwLabel = s.rwMode === 'manual' ? '手动选择' : 'Shizuku';
    const themeLabel = s.theme === 'light' ? '浅色' : (s.theme === 'dark' ? '深色' : '跟随系统');
    const manualActive = s.useMode === 'manualOnly' || s.rwMode === 'manual';
    const folderValue = manualActive ? (s.manualFolderLabel || '未选择目录') : '游戏目录（Shizuku 读取）';
    let hint;
    if (s.useMode === 'manualOnly') {
      hint = '仅手动确认：忽略 Shizuku，始终通过系统文件夹选择器选择存档目录。';
    } else if (s.rwMode === 'manual') {
      hint = '手动选择：只读取你通过系统选择器授权的目录。建议把游戏存档复制到可访问的文件夹后再选择。';
    } else if (sh.authorized) {
      hint = 'Shizuku 已授权，将直接读取游戏目录 Android/data/com.and.games505.Terraria。';
    } else if (sh.binderAlive) {
      hint = 'Shizuku 已连接，点击“Shizuku 状态”完成授权。';
    } else if (sh.installed) {
      hint = 'Shizuku 已安装但服务未运行，请先打开 Shizuku 并启动服务。';
    } else {
      hint = '未安装 Shizuku。可安装并启动 Shizuku，或切换到手动选择目录。';
    }
    return `<div class="settings-page">
      <div class="settings-head">
        <button class="round-btn" data-action="settings-back" aria-label="返回">${icon('arrowLeft')}</button>
        <h1>设置</h1>
      </div>
      <div class="settings-group">
        <div class="settings-section-label">访问文件</div>
        <div class="settings-card">
          ${settingRow('use_mode', 'wrench', '使用方式', useLabel)}
          ${settingRow('rw_mode', 'folder', '读写模式', rwLabel)}
          <button class="settings-row" data-action="fix-shizuku">
            <span class="settings-row-icon">${icon('shield')}</span>
            <span class="settings-row-copy"><span class="settings-row-title">Shizuku 状态</span><span class="settings-row-value ${sh.authorized ? 'is-ok' : ''}">${esc(sh.status || '检测中…')}</span></span>
            <span class="settings-row-chevron">${icon('chevronRight')}</span>
          </button>
          <button class="settings-row" data-action="choose-folder">
            <span class="settings-row-icon">${icon('archive')}</span>
            <span class="settings-row-copy"><span class="settings-row-title">存档目录</span><span class="settings-row-value">${esc(folderValue)}</span></span>
            <span class="settings-row-chevron">${icon('chevronRight')}</span>
          </button>
        </div>
        <p class="settings-footnote">${esc(hint)}</p>
      </div>
      <div class="settings-group">
        <div class="settings-section-label">外观</div>
        <div class="settings-card">
          ${settingRow('theme', 'contrast', '应用主题', themeLabel)}
        </div>
        <p class="settings-footnote">跟随系统会随设备的浅色/深色模式自动切换；也可以固定为浅色或深色。</p>
      </div>
      <div class="settings-group">
        <div class="settings-section-label">关于</div>
        <div class="settings-card">
          <button class="settings-row" data-action="open-github" title="在 GitHub 打开 Terraria Editor 仓库"><span class="settings-row-icon">${icon('github')}</span><span class="settings-row-copy"><span class="settings-row-title">Terraria Editor</span><span class="settings-row-value">版本 0.1</span></span><span class="settings-row-chevron">${icon('chevronRight')}</span></button>
        </div>
      </div>
      <p class="settings-disclaimer">非 Re-Logic 官方产品。物品贴图来自 Terraria Wiki（CC BY-NC-SA 4.0）；游戏数据名录来自 TEdit（MS-PL）。</p>
    </div>`;
  }

  function renderTabs() {
    return `<nav class="tabs" aria-label="编辑分类">${TABS.map((tab) => `<button class="tab-btn ${activeTab === tab.id ? 'active' : ''}" data-action="set-tab" data-tab="${tab.id}" aria-current="${activeTab === tab.id ? 'page' : 'false'}"><img class="tab-icon" src="https://appassets.local/${esc(tab.image)}" alt="" draggable="false"><span>${tab.name}</span></button>`).join('')}</nav>`;
  }

  function renderPage() {
    switch (activeTab) {
      case 'inventory': return renderInventory();
      case 'equipment': return renderEquipment();
      case 'appearance': return renderAppearance();
      case 'storage': return renderStorage();
      case 'buffs': return renderBuffs();
      case 'more': return renderMore();
      default: return renderOverview();
    }
  }

  function render() {
    applyTheme();
    applyResponsiveLayout();
    const topbar = document.getElementById('topbar');
    const main = document.getElementById('main');
    if (!topbar || !main) return;
    if (screen === 'onboarding') {
      topbar.innerHTML = '';
      topbar.className = 'topbar-empty';
      main.innerHTML = renderOnboarding();
    } else if (screen === 'home') {
      topbar.innerHTML = '';
      topbar.className = 'topbar-empty';
      main.innerHTML = renderHome();
    } else if (screen === 'settings') {
      topbar.innerHTML = '';
      topbar.className = 'topbar-empty';
      main.innerHTML = renderSettings();
    } else {
      topbar.className = 'topbar-editor';
      topbar.innerHTML = renderEditorTopbar();
      main.innerHTML = renderEditorMain();
    }
    renderModal();
  }

  // -------------------------------------------------------------------------
  // Welcome screen
  // -------------------------------------------------------------------------

  function welcomeArtSvg() {
    return `<svg viewBox="0 0 540 480" role="img" aria-label="Terraria Editor 像素森林与存档卡片插画">
      <defs>
        <linearGradient id="artBg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#17392e"/><stop offset=".55" stop-color="#0c1e19"/><stop offset="1" stop-color="#071310"/></linearGradient>
        <radialGradient id="artHalo" cx=".5" cy=".48" r=".52"><stop offset="0" stop-color="#5de0a0" stop-opacity=".36"/><stop offset=".55" stop-color="#2b9c74" stop-opacity=".13"/><stop offset="1" stop-color="#0c1e19" stop-opacity="0"/></radialGradient>
        <linearGradient id="artGem" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#b7ffdc"/><stop offset=".45" stop-color="#4fda9b"/><stop offset="1" stop-color="#1f8e68"/></linearGradient>
        <linearGradient id="artGold" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffe4a0"/><stop offset="1" stop-color="#d69b3e"/></linearGradient>
        <pattern id="artGrid" width="32" height="32" patternUnits="userSpaceOnUse"><path d="M32 0H0V32" fill="none" stroke="#b5e7c9" stroke-opacity=".08" stroke-width="1"/></pattern>
        <filter id="artSoft" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="14"/></filter>
      </defs>
      <rect x="8" y="10" width="524" height="460" rx="34" fill="url(#artBg)" stroke="#b5e7c9" stroke-opacity=".18"/>
      <rect x="8" y="10" width="524" height="460" rx="34" fill="url(#artGrid)"/>
      <circle cx="274" cy="214" r="186" fill="url(#artHalo)"/>
      <circle cx="274" cy="214" r="132" fill="none" stroke="#7ce5af" stroke-opacity=".15" stroke-width="1.5" stroke-dasharray="4 10"/>
      <circle cx="274" cy="214" r="158" fill="none" stroke="#7ce5af" stroke-opacity=".09" stroke-width="1.5"/>
      <g opacity=".55" fill="#f3c971"><rect x="82" y="94" width="5" height="5"/><rect x="448" y="118" width="4" height="4"/><rect x="468" y="280" width="6" height="6"/><rect x="118" y="308" width="4" height="4"/><rect x="426" y="64" width="3" height="3"/><rect x="56" y="212" width="3" height="3"/></g>
      <g opacity=".45" stroke="#6fe0a5" stroke-width="1.5" stroke-linecap="round"><path d="M109 175v12M103 181h12M438 172v10M433 177h10M112 348v10M107 353h10"/></g>
      <g transform="translate(128 88)">
        <rect x="98" y="182" width="36" height="118" rx="7" fill="#8a5f35"/><rect x="109" y="182" width="9" height="118" fill="#c78d48" opacity=".7"/>
        <rect x="74" y="52" width="86" height="44" rx="8" fill="#236e56"/><rect x="41" y="84" width="150" height="52" rx="9" fill="#2f8f6d"/><rect x="60" y="126" width="113" height="44" rx="9" fill="#3bb181"/><rect x="88" y="160" width="59" height="36" rx="8" fill="#51c492"/>
        <g fill="#a9f5ca" opacity=".62"><rect x="88" y="64" width="20" height="12" rx="2"/><rect x="120" y="72" width="24" height="10" rx="2"/><rect x="56" y="98" width="24" height="14" rx="2"/><rect x="142" y="102" width="28" height="14" rx="2"/><rect x="78" y="138" width="22" height="12" rx="2"/><rect x="122" y="146" width="26" height="12" rx="2"/><rect x="102" y="168" width="18" height="10" rx="2"/></g>
        <g fill="url(#artGold)"><rect x="154" y="43" width="8" height="24" rx="2"/><rect x="146" y="51" width="24" height="8" rx="2"/><rect x="155" y="43" width="6" height="24" rx="2"/><rect x="146" y="52" width="24" height="6" rx="2"/></g>
        <g fill="#0d281d" opacity=".5"><rect x="98" y="227" width="36" height="5" rx="2"/><rect x="98" y="264" width="36" height="5" rx="2"/></g>
      </g>
      <g transform="translate(286 258) rotate(7 112 73)">
        <rect x="6" y="12" width="226" height="146" rx="23" fill="#000" opacity=".26" filter="url(#artSoft)"/>
        <rect x="0" y="0" width="226" height="146" rx="22" fill="#112b23" stroke="#8ce6b6" stroke-opacity=".45"/>
        <rect x="0" y="0" width="226" height="38" rx="22" fill="#1a4436"/><rect x="0" y="22" width="226" height="16" fill="#1a4436"/>
        <circle cx="23" cy="19" r="5" fill="#70e5a5"/><circle cx="41" cy="19" r="5" fill="#f3c971" opacity=".8"/><circle cx="59" cy="19" r="5" fill="#6c9cff" opacity=".75"/>
        <rect x="94" y="13" width="108" height="12" rx="6" fill="#0a1e17" opacity=".65"/>
        <g transform="translate(22 59)"><rect width="38" height="38" rx="12" fill="#2d8e6c"/><path d="M10 25V14h5v11zM20 27V10h5v17zM15 19h5v5h-5z" fill="#c1f8d9" opacity=".9"/><path d="M18 9h5v4h-5zM18 10h12v4H18z" fill="#d5f8e3" opacity=".85"/></g>
        <text x="74" y="72" fill="#e7f7ed" font-family="monospace" font-weight="700" font-size="16">relogic</text>
        <text x="74" y="92" fill="#78dba7" font-family="monospace" font-size="12">version 329</text>
        <g><rect x="22" y="113" width="69" height="10" rx="5" fill="#76dcae" opacity=".8"/><rect x="101" y="113" width="45" height="10" rx="5" fill="#f3c971" opacity=".6"/><rect x="158" y="113" width="46" height="10" rx="5" fill="#77a6ff" opacity=".55"/></g>
        <rect x="22" y="132" width="160" height="4" rx="2" fill="#f4fff7" opacity=".14"/>
      </g>
      <g transform="translate(72 356)"><rect width="158" height="62" rx="18" fill="#0b1d18" stroke="#a0ddbb" stroke-opacity=".2"/><circle cx="28" cy="31" r="13" fill="#2a8d6c"/><path d="m22 31 4.3 4.3L34 27.5" fill="none" stroke="#d5fbe3" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/><text x="51" y="28" fill="#d9eee1" font-size="13" font-family="sans-serif" font-weight="700">原档保真校验</text><text x="51" y="45" fill="#7dcda3" font-family="monospace" font-size="10">AES-128 · SHA-256</text></g>
      <g transform="translate(421 62) rotate(4)"><rect width="54" height="54" rx="17" fill="#1c3a2e" stroke="#f3c971" stroke-opacity=".35"/><path d="m27 12 4.6 9.3 10.3 1.5-7.5 7.3 1.8 10.3L27 35.5l-9.2 4.9 1.8-10.3-7.5-7.3 10.3-1.5z" fill="#f3c971"/></g>
    </svg>`;
  }

  function renderWelcome() {
    return `<section class="welcome">
      <div class="welcome-copy">
        <span class="eyebrow">OFFLINE PLAYER SAVE EDITOR</span>
        <h1>你的泰拉瑞亚角色，<br><em>由你定义。</em></h1>
        <p class="lead">Terraria Editor 是一款为 Android 打造的本地玩家存档修改器。专为 Terraria 1.4.6 的 329 版玩家文件设计，让属性、背包、装备与外观调整变得清晰而可靠。</p>
        <div class="welcome-actions">
          <button class="btn btn-primary btn-lg" data-action="open-file">${icon('folder')}<span>选择一个 .plr 存档</span></button>
          <span class="privacy-note">${icon('lock')}完全离线 · 无网络权限</span>
        </div>
        <div class="feature-chips">
          <span class="chip">${icon('check')}<b>Terraria 1.4.6</b> · 格式 329</span>
          <span class="chip">${icon('check')}<b>双向校验</b> · 解析与加密往返</span>
          <span class="chip">${icon('check')}<b>原档保护</b> · 通过系统“另存为”写回</span>
          <span class="chip">${icon('sparkles')}<b>6000+</b> 物品中文名录</span>
        </div>
      </div>
      <div class="welcome-art">${welcomeArtSvg()}</div>
    </section>
    <section class="feature-row">
      <article class="feature-card"><div class="feature-icon">${icon('sliders')}</div><h3>该改的，都能改</h3><p>身份与难度、生命魔力、永久强化、背包与装备、外观配色、四类存储、增益和旅途能力。</p></article>
      <article class="feature-card"><div class="feature-icon">${icon('shield')}</div><h3>稳一点，再稳一点</h3><p>每一项字段都按 329 版结构读写；载入时先验证“解析后再写出”和“重新加密”都与原数据一致。</p></article>
      <article class="feature-card"><div class="feature-icon">${icon('search')}</div><h3>物品搜中文</h3><p>不必死记物品 ID：搜索“天顶剑”“泰拉刃”或直接输入编号，就能选中要放入槽位的物品。</p></article>
      <article class="feature-card"><div class="feature-icon">${icon('lock')}</div><h3>文件只在本机</h3><p>没有网络权限，也不会上传存档。你通过 Android 文件选择器明确指定读写的文件。</p></article>
    </section>
    <section class="steps-card">
      <div class="steps-title">四步开始修改<small>建议全程保持游戏关闭</small></div>
      <div class="steps-grid">
        <div class="step"><b>1</b><span>备份原始角色文件，或确认游戏云存档已同步。</span></div>
        <div class="step"><b>2</b><span>点击“打开存档”，选择玩家目录中的 .plr 文件。</span></div>
        <div class="step"><b>3</b><span>按分类修改字段；每次“保存”只更新内存中的待写内容。</span></div>
        <div class="step"><b>4</b><span>“另存为 .plr”导出新文件，用它替换原角色再启动游戏。</span></div>
      </div>
    </section>`;
  }

  // -------------------------------------------------------------------------
  // Hero
  // -------------------------------------------------------------------------

  function totalItemCount(p) {
    const groups = [p.inventory, p.armor, p.dye, p.miscEquips, p.miscDyes, p.bank1, p.bank2, p.bank3, p.bank4];
    return groups.reduce((sum, arr) => sum + arr.filter((item) => item.id !== 0).length, 0);
  }
  function favoriteCount(p) {
    const groups = [p.inventory, p.armor, p.dye, p.bank4];
    p.loadouts.forEach((loadout) => { groups.push(loadout.armor, loadout.dye); });
    return groups.reduce((sum, arr) => sum + arr.filter((item) => item.id !== 0 && item.fav).length, 0);
  }
  function activeBuffCount(p) { return p.buffs.filter((buff) => buff.id !== 0).length; }

  // -------------------------------------------------------------------------
  // Overview page
  // -------------------------------------------------------------------------

  function flagsPayloadFromState(overrides = {}) {
    const source = Object.assign({}, state.player.flags, overrides);
    const payload = {};
    FLAG_KEYS.forEach((key) => { payload[key] = Boolean(source[key]); });
    payload.anglerQuestsFinished = source.anglerQuestsFinished;
    payload.taxMoney = source.taxMoney;
    payload.golferScoreAccumulated = source.golferScoreAccumulated;
    payload.deathsPve = source.deathsPve;
    payload.deathsPvp = source.deathsPvp;
    return payload;
  }

  function toggleFlag(key) {
    const current = Boolean(state.player.flags[key]);
    applyUpdate('flags', flagsPayloadFromState({ [key]: !current }), '永久强化已更新');
  }

  function upgradeGrid() {
    const flags = state.player.flags;
    return `<div class="upgrade-grid">${UPGRADES.map((u) => `<button type="button" class="upgrade-card ${flags[u.key] ? 'on' : ''}" data-action="toggle-flag" data-key="${u.key}" aria-pressed="${flags[u.key] ? 'true' : 'false'}" title="点击切换：${esc(u.title)}"><span class="upgrade-icon">${spriteImg(u.itemId, 'upgrade-item-sprite') || icon(u.icon)}</span><span class="upgrade-copy"><span class="upgrade-title">${esc(u.title)}</span><span class="upgrade-desc">${esc(u.desc)}</span></span><span class="sw" aria-hidden="true"></span></button>`).join('')}</div>`;
  }

  function flowRow(label, used, total, tone = '') {
    const pct = total > 0 ? Math.max(0, Math.min(100, Math.round((used / total) * 100))) : 0;
    return `<div class="flow-row"><div class="flow-row-head"><span><b>${esc(label)}</b></span><span class="mono">${used} / ${total}</span></div><div class="flow-bar"><span class="flow-fill ${tone}" style="width:${pct}%"></span></div></div>`;
  }

  function renderIdentityEditor() {
    const p = state.player;
    const difficultySelected = (id) => (Number(p.difficulty) === Number(id) ? 'checked' : '');
    return `<form data-form="identity" id="identity-form" novalidate>
        <div class="form-grid">
          <div class="field full"><label for="id-name">玩家名 <span>最多 20 个字符</span></label><input id="id-name" class="input" type="text" maxlength="20" value="${esc(p.name)}" autocomplete="off" spellcheck="false" placeholder="玩家名"></div>
          <div class="field full identity-vitals-field">${renderVitalsButtons()}</div>
          <div class="field full"><span class="field-label">角色难度</span><div class="choice-row">${DIFFICULTIES.map((d) => `<label class="choice-pill"><input type="radio" name="difficulty" id="id-diff-${d.id}" value="${d.id}" ${difficultySelected(d.id)}><span>${esc(d.name)}</span></label>`).join('')}</div></div>
          <div class="field"><label for="id-team">队伍</label><select id="id-team" class="select">${TEAMS.map((t) => `<option value="${t.id}" ${Number(p.team) === Number(t.id) ? 'selected' : ''}>${esc(t.name)}</option>`).join('')}</select></div>
        </div>
      </form>`;
  }

  function renderOverview() {
    const unlocked = UPGRADES.filter((u) => state.player.flags[u.key]).length;
    return `<div class="stack overview-stack">
      <section class="card overview-profile">
        ${renderIdentityEditor()}
        <div class="section-divider"></div>
        ${renderEditorSummary()}
      </section>
      <section class="card">
        <div class="card-head"><div><h2 class="card-title">永久强化</h2></div><span class="badge mode">已启用 ${unlocked} / ${UPGRADES.length} 项</span></div>
        ${upgradeGrid()}
      </section>
    </div>`;
  }

  // -------------------------------------------------------------------------
  // Slot rendering shared by inventory / equipment / banks
  // -------------------------------------------------------------------------

  function itemSlot(item, section, index, options = {}) {
    const caption = options.caption != null ? options.caption : String(index + 1).padStart(2, '0');
    const loadoutAttr = options.loadout != null ? ` data-loadout="${options.loadout}"` : '';
    const base = `data-action="open-item" data-section="${section}" data-index="${index}"${loadoutAttr}`;
    if (!item || item.id === 0) {
      return `<button type="button" class="slot empty" ${base} aria-label="编辑空槽位 ${esc(caption)}"><span class="slot-no">${esc(caption)}</span><span class="slot-empty-label">空槽位</span></button>`;
    }
    const info = itemInfo(item.id);
    const pName = prefixName(item.prefix);
    const tone = Math.abs(Number(item.id)) % 6;
    const stack = item.stack > 1 ? `<span class="slot-stack">×${item.stack}</span>` : '';
    const prefix = item.prefix > 0 ? `<span class="slot-prefix">${esc(pName)}</span>` : '';
    const sprite = spriteUrl(item.id);
    const orb = sprite
      ? `<span class="slot-orb has-sprite"><img class="slot-sprite" src="${esc(sprite)}" alt="" draggable="false" loading="lazy" onerror="this.parentElement.classList.remove('has-sprite');this.parentElement.textContent='${item.id}';"></span>`
      : `<span class="slot-orb">${item.id}</span>`;
    return `<button type="button" class="slot tone-${tone}" ${base} title="#${item.id} ${esc(info.name)}${item.prefix > 0 ? ' · ' + esc(pName) : ''}" aria-label="编辑 ${esc(info.name)}，槽位 ${esc(caption)}"><span class="slot-top"><span class="slot-no">${esc(caption)}</span>${item.fav ? `<span class="slot-star">${spriteImg(75, 'slot-star-icon') || icon('star')}</span>` : ''}</span>${orb}<span class="slot-name">${esc(info.name)}</span><span class="slot-meta">${stack}${prefix}</span></button>`;
  }

  function equipmentCaption(index) {
    if (index < 3) return ['头盔', '胸甲', '护腿'][index];
    if (index < 10) return `饰品 ${index - 2}`;
    if (index < 13) return ['社交头盔', '社交胸甲', '社交护腿'][index - 10];
    return `社交饰品 ${index - 12}`;
  }

  function subTabs(items, current, actionName) {
    return `<div class="segmented${items.length > 3 ? ' segmented-many' : ''}">${items.map((item) => `<button type="button" class="${current === item.key ? 'active' : ''}" data-action="${actionName}" data-sub="${item.key}">${esc(item.name)}${item.dot ? '<span class="using-dot" aria-hidden="true"></span>' : ''}</button>`).join('')}</div>`;
  }

  function renderInventory() {
    const p = state.player;
    const key = INVENTORY_TABS[invSub] ? invSub : 'main';
    const conf = INVENTORY_TABS[key];
    const slice = p.inventory.slice(conf.start, conf.end);
    const used = slice.filter((item) => item.id !== 0).length;
    const tabs = Object.keys(INVENTORY_TABS).map((k) => ({ key: k, name: INVENTORY_TABS[k].name }));
    return `<div class="stack">
      <section class="card">
        <div class="subhead">
          <div><h2 class="card-title">随身背包</h2></div>
          ${subTabs(tabs, key, 'set-inv-sub')}
        </div>
      <div class="subhead" style="margin-bottom:12px"><div class="subhead-meta">${esc(conf.name)} · 已使用 <b class="muted">${used}</b> / ${slice.length} 格</div></div>
        <div class="slots">${slice.map((item, offset) => itemSlot(item, 'inventory', conf.start + offset, { caption: String(conf.start + offset + 1).padStart(2, '0') })).join('')}</div>
      </section>
      
    </div>`;
  }

  // -------------------------------------------------------------------------
  // Equipment page
  // -------------------------------------------------------------------------

  function renderEquipment() {
    const p = state.player;
    const valid = /^loadout-[0-2]$/.test(equipSub);
    if (!valid) equipSub = 'loadout-0';
    const tabs = [0, 1, 2].map((i) => ({ key: `loadout-${i}`, name: `预设 ${i + 1}`, dot: p.currentLoadoutIndex === i }));
    let body;
    if (equipSub === 'current') {
      body = `
        <div class="sub-section">
          <div class="subhead"><div class="subhead-title">${spriteImg(81, 'page-item-icon') || icon('vest')}生效装备与社交外观</div><span class="subhead-meta">20 格 · 头盔 / 胸甲 / 护腿 / 饰品 / 社交栏</span></div>
          <div class="slots">${p.armor.slice(0, 10).map((item, i) => itemSlot(item, 'armor', i, { caption: equipmentCaption(i) })).join('')}</div>
          <div class="subhead social-slots-title"><div class="subhead-title">${spriteImg(239, 'page-item-icon') || icon('user')}社交栏</div></div>
          <div class="slots">${p.armor.slice(10, 20).map((item, i) => itemSlot(item, 'armor', i + 10, { caption: equipmentCaption(i + 10) })).join('')}</div>
        </div>
        <div class="sub-section">
          <div class="subhead"><div class="subhead-title">${spriteImg(1066, 'page-item-icon') || icon('palette')}染料</div><span class="subhead-meta">10 格</span></div>
          <div class="slots">${p.dye.map((item, i) => itemSlot(item, 'dye', i, { caption: `染料 ${i + 1}` })).join('')}</div>
        </div>
        <div class="sub-section">
          <div class="grid-2">
            <div><div class="subhead"><div class="subhead-title">${spriteImg(5114, 'page-item-icon') || icon('bag')}功能装备</div></div><div class="slots cols-5">${p.miscEquips.map((item, i) => itemSlot(item, 'miscEquips', i, { caption: MISC_EQUIP_LABELS[i] })).join('')}</div></div>
            <div><div class="subhead"><div class="subhead-title">${spriteImg(2870, 'page-item-icon') || icon('drop')}功能染料</div></div><div class="slots cols-5">${p.miscDyes.map((item, i) => itemSlot(item, 'miscDyes', i, { caption: MISC_DYE_LABELS[i] })).join('')}</div></div>
          </div>
        </div>
        `;
    } else {
      const li = Number(equipSub.slice(-1));
      const loadout = p.loadouts[li];
      const active = p.currentLoadoutIndex === li;
      body = `
        <div class="sub-section">
          <div class="subhead"><div class="subhead-title">${spriteImg(81, 'page-item-icon')}预设 ${li + 1} · 装备</div><span class="subhead-meta">20 格${active ? ' · <span class="accent">当前使用中</span>' : ''}</span></div>
          <div class="slots">${loadout.armor.slice(0, 10).map((item, i) => itemSlot(item, 'loadoutArmor', i, { caption: equipmentCaption(i), loadout: li })).join('')}</div>
          <div class="subhead social-slots-title"><div class="subhead-title">${spriteImg(239, 'page-item-icon') || icon('user')}社交栏</div></div>
          <div class="slots">${loadout.armor.slice(10, 20).map((item, i) => itemSlot(item, 'loadoutArmor', i + 10, { caption: equipmentCaption(i + 10), loadout: li })).join('')}</div>
        </div>
        <div class="sub-section">
          <div class="subhead"><div class="subhead-title">${spriteImg(1066, 'page-item-icon')}预设 ${li + 1} · 染料</div><span class="subhead-meta">10 格</span></div>
          <div class="slots">${loadout.dye.map((item, i) => itemSlot(item, 'loadoutDye', i, { caption: `染料 ${i + 1}`, loadout: li })).join('')}</div>
        </div>
        <div class="sub-section">
          <div class="grid-2">
            <div><div class="subhead"><div class="subhead-title">${spriteImg(5114, 'page-item-icon') || icon('bag')}功能装备</div></div><div class="slots cols-5">${p.miscEquips.map((item, i) => itemSlot(item, 'miscEquips', i, { caption: MISC_EQUIP_LABELS[i] })).join('')}</div></div>
            <div><div class="subhead"><div class="subhead-title">${spriteImg(2870, 'page-item-icon') || icon('drop')}功能染料</div></div><div class="slots cols-5">${p.miscDyes.map((item, i) => itemSlot(item, 'miscDyes', i, { caption: MISC_DYE_LABELS[i] })).join('')}</div></div>
          </div>
        </div>
        <div class="sub-section">
          <div class="subhead"><div class="subhead-title">隐藏外观标记</div><span class="subhead-meta">10 项 · 原样保留</span></div>
          <div class="badge-row">${loadout.hide.map((hidden, i) => `<span class="badge ${hidden ? 'mode' : ''}">${spriteImg(hidden ? 888 : 5452, 'badge-item-icon') || icon(hidden ? 'eye' : 'check')}槽位 ${i + 1} · ${hidden ? '隐藏' : '显示'}</span>`).join('')}</div>
        </div>
        `;
    }
    return `<div class="stack">
      <section class="card">
        <div class="subhead"><div><h2 class="card-title">装备与预设</h2></div>${subTabs(tabs, equipSub, 'set-equip-sub')}</div>
        ${body}
      </section>
    </div>`;
  }

  // -------------------------------------------------------------------------
  // Storage page
  // -------------------------------------------------------------------------

  function renderStorage() {
    const p = state.player;
    const valid = BANKS.some((bank) => bank.key === bankSub);
    if (!valid) bankSub = 'bank1';
    const bank = BANKS.find((b) => b.key === bankSub);
    const items = p[bankSub];
    const used = items.filter((item) => item.id !== 0).length;
    const bankNotes = {
      bank1: '猪猪存钱罐的前四格通常存放钱币，其余格位可以放各种物品。使用 9 字节记录（ID、数量、修饰词）。',
      bank2: '保险箱与猪猪存钱罐结构相同，也是 40 个 9 字节槽位。它不会保存物品的收藏标记。',
      bank3: '守护者熔炉是 1.4.0.1 之后新增的存储空间，共 40 格；即使当前为空，也会完整保留槽位结构。',
      bank4: '虚空袋的每个槽位使用 10 字节记录，额外包含收藏标记。袋子的颜色等信息保存在后面的独立字节中。'
    };
    return `<div class="stack">
      <section class="card">
        <div class="subhead"><div><h2 class="card-title">四类存储空间</h2></div>${subTabs(BANKS, bankSub, 'set-bank-sub')}</div>
        <div class="subhead" style="margin-bottom:12px"><div class="subhead-title">${spriteImg(bank.itemId, 'page-item-icon') || icon(bank.icon)}${esc(bank.name)}</div><span class="subhead-meta">已使用 <b class="muted">${used}</b> / 40 格</span></div>
        <div class="slots">${items.map((item, i) => itemSlot(item, bankSub, i, { caption: String(i + 1).padStart(2, '0') })).join('')}</div>
      </section>
      
    </div>`;
  }

  // -------------------------------------------------------------------------
  // Appearance page
  // -------------------------------------------------------------------------

  function colorFields(colors) {
    return COLOR_META.map((meta) => {
      const hex = hexFromRgb(colors[meta.key] || [255, 255, 255]);
      return `<div class="color-item"><input type="color" data-color-key="${meta.key}" value="${hex}" aria-label="${esc(meta.name)}颜色"><div class="color-copy"><span class="color-name">${esc(meta.name)}</span><input class="hex-input" id="color-${meta.key}-hex" data-hex-key="${meta.key}" value="${hex}" maxlength="7" spellcheck="false" autocomplete="off" aria-label="${esc(meta.name)}十六进制颜色"></div></div>`;
    }).join('');
  }

  function renderAppearance() {
    const p = state.player;
    return `<form class="card appearance-form" data-form="appearance" novalidate>
      <div class="card-head"><div><h2 class="card-title">角色外观</h2></div></div>
      
      <div class="form-grid" style="margin-top:16px">
        <div class="field"><label for="app-hair">发型编号 <span>0 – 227</span></label><input id="app-hair" class="input mono" type="number" inputmode="numeric" min="0" max="227" value="${p.hairStyle}"></div>
        <div class="field"><label for="app-hair-dye">发色染料编号 <span>0 – 255</span></label><input id="app-hair-dye" class="input mono" type="number" inputmode="numeric" min="0" max="255" value="${p.hairDye}"><p class="hint">0 表示不使用染料；1–12 为游戏内发色染料。</p></div>
        <div class="field"><label for="app-skin">皮肤变体</label><select id="app-skin" class="select">${Array.from({ length: 10 }, (_, i) => `<option value="${i}" ${p.skinVariant === i ? 'selected' : ''}>${i} · ${i < 4 ? '男性体型' : '女性体型'}</option>`).join('')}</select></div>
        <div class="field"><label for="app-hide-misc">隐藏杂项位掩码 <span>0 – 255</span></label><input id="app-hide-misc" class="input mono" type="number" inputmode="numeric" min="0" max="255" value="${p.hideMisc}"><p class="hint">这是一个 8 位开关集合，控制宠物、坐骑等功能装备的外观显示。</p></div>
      </div>
      <div class="section-divider"></div>
      <div class="subhead"><div class="subhead-title">${spriteImg(1066, 'page-item-icon') || icon('palette')}七组配色</div><span class="subhead-meta">点击色块，或直接输入 #RRGGBB</span></div>
      <div class="color-grid">${colorFields(p.colors)}</div>
      <div class="section-divider"></div>
      <div class="subhead"><div class="subhead-title">${spriteImg(888, 'page-item-icon') || icon('eye')}隐藏饰品外观</div><span class="subhead-meta">10 个开关 · 不影响装备属性</span></div>
      <div class="hide-grid">${p.hideVisibleAccessory.map((hidden, i) => `<label class="hide-chip"><input type="checkbox" id="hide-vis-${i}" ${hidden ? 'checked' : ''}>槽位 ${i + 1}</label>`).join('')}</div>
    </form>`;
  }

  // -------------------------------------------------------------------------
  // More page: Journey powers, buffs, file integrity details
  // -------------------------------------------------------------------------

  function powerRow(meta) {
    const entry = getPower(meta.id);
    const value = powerVisual(meta.id);
    let control;
    if (meta.type === 'bool') {
      control = `<label class="toggle"><input type="checkbox" data-power-bool data-power-id="${meta.id}" ${value ? 'checked' : ''} aria-label="${esc(meta.name)}"><span aria-hidden="true"></span></label>`;
    } else {
      control = `<div class="range-wrap"><input type="range" min="0" max="1" step="0.01" value="${Number(value).toFixed(2)}" data-power-float data-power-id="${meta.id}" aria-label="${esc(meta.name)}"><output class="range-value" id="power-value-${meta.id}">${Number(value).toFixed(2)}</output></div>`;
    }
    const missing = entry ? '' : ' · 尚未记录，显示默认值';
    return `<div class="power-row"><span class="power-icon">${spriteImg(meta.itemId, 'page-item-icon') || icon(meta.icon)}</span><div><span class="power-title">${esc(meta.name)}</span><span class="power-desc">${esc(meta.desc)}${missing}</span></div><div class="power-control">${control}</div></div>`;
  }

  function renderBuffs() {
    const p = state.player;
    const slots = p.buffs.map((buff, slot) => {
      if (buff.id === 0) {
        return `<button type="button" class="buff-slot empty" data-action="pick-buff-slot" data-slot="${slot}" title="从全增益列表添加">
          <span class="buff-slot-icon">${icon('sparkles')}</span>
          <span class="buff-slot-copy"><span class="buff-slot-name">无增益</span><span class="buff-slot-time">0 秒</span></span>
        </button>`;
      }
      const info = buffInfo(buff.id);
      return `<button type="button" class="buff-slot active" data-action="open-buff" data-slot="${slot}" title="${esc(info && info.desc ? info.desc : '编辑增益')}">
        <span class="buff-slot-icon">${buffIconHtml(buff.id) || icon('sparkles')}</span>
        <span class="buff-slot-copy"><span class="buff-slot-name">${esc(buffName(buff.id))}</span><span class="buff-slot-time">${esc(formatDuration(buff.timeTicks))}</span></span>
      </button>`;
    }).join('');
    return `<div class="stack">
      <section class="card">
        <div class="subhead"><div><h2 class="card-title">药水增益与其他效果</h2></div><div class="buff-toolbar">
          <button class="btn btn-soft btn-sm" type="button" data-action="open-buff-list">${icon('plus')}全增益列表</button>
        </div></div>
        <div class="buff-slot-grid">${slots}</div>
      </section>
    </div>`;
  }

  function renderMore() {
    const p = state.player;
    const m = state.meta;
    const revision = m.fileRevision != null ? m.fileRevision : p.fileRevision;
    return `<div class="grid-2">
      <div class="stack">
        <section class="card">
          <div class="subhead"><div><h2 class="card-title">旅途能力</h2></div><span class="badge ${p.difficulty === 3 ? 'mode' : 'gold'}">${p.difficulty === 3 ? '当前为旅行模式' : '当前非旅行模式'}</span></div>
          <div class="power-list">${POWERS.map(powerRow).join('')}</div>
          <p class="hint">时间流速、难度与生成速率为 <b>0.00 – 1.00</b> 的浮点值；首次调整会新增对应记录并保留已有能力的顺序。</p>
        </section>
      </div>
      <div class="stack">
        <section class="card">
          <div class="card-head"><div><h2 class="card-title">存档信息</h2></div></div>
          <div class="info-grid">
            <div class="info-cell"><span class="info-key">玩家文件版本</span><span class="info-value">${m.version} · ${esc(m.versionLabel)}</span></div>
            <div class="info-cell"><span class="info-key">文件修订号 Revision</span><span class="info-value">${revision}${m.dirty ? '（保存后）' : ''}</span></div>
            <div class="info-cell"><span class="info-key">载入时大小</span><span class="info-value">${m.inputBytes} B</span></div>
            <div class="info-cell"><span class="info-key">标准输出密文</span><span class="info-value">${m.canonicalBytes} B</span></div>
            <div class="info-cell"><span class="info-key">明文字节数（去填充）</span><span class="info-value">${m.plainBytes} B</span></div>
            <div class="info-cell"><span class="info-key">载入时尾随零字节</span><span class="info-value">${m.trailingZeroBytes} B（已规范化）</span></div>
            <div class="info-cell"><span class="info-key">出生点 / 旅途献祭</span><span class="info-value">${m.spawnPoints} / ${m.sacrifices} 条</span></div>
            <div class="info-cell"><span class="info-key">状态</span><span class="info-value ${m.dirty ? 'gold' : 'accent'}">${m.dirty ? '有未保存修改' : '与已保存版本一致'}</span></div>
          </div>
          <div class="sha-box"><div class="sha-label">${spriteImg(156, 'page-item-icon') || icon('shield')}当前待写出内容的 SHA-256</div><code class="sha">${esc(m.sha256)}</code></div>
        </section>
      </div>
    </div>`;
  }

  // -------------------------------------------------------------------------
  // Modals
  // -------------------------------------------------------------------------

  const STACK_SECTIONS = new Set(['inventory', 'bank1', 'bank2', 'bank3', 'bank4', 'loadoutArmor', 'loadoutDye']);
  const FAVORITE_SECTIONS = new Set(['inventory', 'armor', 'dye', 'bank4', 'loadoutArmor', 'loadoutDye']);

  function getItemAt(section, index, loadout) {
    const p = state.player;
    switch (section) {
      case 'inventory': return p.inventory[index];
      case 'armor': return p.armor[index];
      case 'dye': return p.dye[index];
      case 'miscEquips': return p.miscEquips[index];
      case 'miscDyes': return p.miscDyes[index];
      case 'bank1': return p.bank1[index];
      case 'bank2': return p.bank2[index];
      case 'bank3': return p.bank3[index];
      case 'bank4': return p.bank4[index];
      case 'loadoutArmor': return p.loadouts[loadout].armor[index];
      case 'loadoutDye': return p.loadouts[loadout].dye[index];
      default: return null;
    }
  }

  function itemContextLabel(section, index, loadout) {
    if (section === 'inventory') {
      if (index < 50) return `主背包 · 槽位 ${String(index + 1).padStart(2, '0')}`;
      if (index < 54) return `钱币 · 槽位 ${String(index - 49).padStart(2, '0')}`;
      return `弹药 · 槽位 ${String(index - 53).padStart(2, '0')}`;
    }
    if (section === 'armor') return `当前装备 · ${equipmentCaption(index)}`;
    if (section === 'dye') return `当前染料 · 染料 ${index + 1}`;
    if (section === 'miscEquips') return `功能装备 · ${MISC_EQUIP_LABELS[index]}`;
    if (section === 'miscDyes') return `功能染料 · ${MISC_DYE_LABELS[index]}`;
    const bank = BANKS.find((b) => b.key === section);
    if (bank) return `${bank.name} · 槽位 ${String(index + 1).padStart(2, '0')}`;
    if (section === 'loadoutArmor') return `预设 ${Number(loadout) + 1} · ${equipmentCaption(index)}`;
    if (section === 'loadoutDye') return `预设 ${Number(loadout) + 1} · 染料 ${index + 1}`;
    return `槽位 ${index + 1}`;
  }

  function openItemModal(section, index, loadout) {
    const item = getItemAt(section, index, loadout);
    if (!item) {
      toast('找不到这个物品槽位。', 'error');
      return;
    }
    modalState = {
      type: 'item',
      section,
      index,
      loadout,
      label: itemContextLabel(section, index, loadout),
      hasStack: STACK_SECTIONS.has(section),
      favSupported: FAVORITE_SECTIONS.has(section)
    };
    renderModal();
  }

  function renderItemModal() {
    const m = modalState;
    const item = getItemAt(m.section, m.index, m.loadout);
    if (!item) return '';
    const info = itemInfo(item.id);
    const maxStack = item.id !== 0 ? Math.max(1, info.maxStack || 9999) : 9999;
    return `<div class="modal-backdrop">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="item-modal-title">
        <div class="modal-head"><div><h2 class="modal-title" id="item-modal-title">编辑物品</h2><p class="modal-sub">${esc(m.label)}</p></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
        <div class="item-preview"><span class="item-preview-orb ${spriteUrl(item.id) ? 'has-sprite' : ''}" id="modal-preview-orb">${item.id === 0 ? '—' : (spriteUrl(item.id) ? spriteImg(item.id, 'preview-sprite') : item.id)}</span><div class="item-preview-copy"><span class="item-preview-name" id="modal-preview-name">${esc(item.id === 0 ? '空槽位' : info.name)}</span><span class="item-preview-id" id="modal-preview-id">${item.id === 0 ? '将下方 ID 设为非零值即可放入物品' : `物品 ID ${item.id} · 中文名录`}</span></div>${m.favSupported ? `<button type="button" class="item-fav-toggle ${item.fav ? 'is-fav' : ''}" id="modal-item-fav-toggle" data-action="toggle-item-fav" aria-pressed="${item.fav}" aria-label="收藏这个物品" title="${item.fav ? '取消收藏' : '收藏这个物品'}">${icon('star')}</button>` : ''}</div>
        <form data-form="item-modal" id="item-modal-form" novalidate>
          <label class="search-label" for="modal-search">搜索物品名称或 ID</label>
          <div class="search-wrap">${icon('search', 'search-icon')}<input class="input" id="modal-search" type="search" placeholder="例如：天顶剑、泰拉刃、4956" autocomplete="off" spellcheck="false" data-search="item"></div>
          <div class="item-search-results" id="item-search-results"></div>
          <div class="form-grid modal-form-grid">
            <div class="field"><label for="modal-item-id">物品 ID <span>0 表示清空</span></label><input class="input mono" id="modal-item-id" type="number" inputmode="numeric" min="0" max="${MAX_ITEM_ID}" value="${item.id}"></div>
            <div class="field"><label for="modal-item-stack">数量 / 堆叠 <span>1 – ${maxStack}</span></label><input class="input mono" id="modal-item-stack" type="number" inputmode="numeric" min="1" max="${maxStack}" value="${item.id === 0 ? 0 : item.stack}" ${m.hasStack ? '' : 'disabled'}><p class="hint" id="modal-stack-hint">${m.hasStack ? '不能超过该物品的堆叠上限。' : '此槽位的数量固定为 1，不单独存储。'}</p></div>
            <div class="field"><span class="field-label">修饰词</span><input type="hidden" id="modal-item-prefix" value="${item.prefix}"><button type="button" class="input prefix-picker-trigger" id="prefix-picker-trigger" data-action="open-prefix-picker"><span>${esc(prefixDisplayName(item.prefix))}</span>${icon('chevronRight')}</button></div>
            ${m.favSupported ? '' : `<div class="field"><span class="field-label">收藏标记</span><p class="hint" style="margin-top:12px">该槽位的记录格式不包含收藏标记。</p></div>`}
          </div>
          <div class="modal-foot"><button class="btn btn-danger btn-sm" type="button" data-action="modal-clear">${icon('trash')}清空槽位</button><span class="push"></span><button class="btn btn-ghost" type="button" data-action="modal-close">取消</button><button class="btn btn-primary" type="submit">确定</button></div>
        </form>
      </section>
    </div>`;
  }

  function openBuffModal(slot) {
    const p = state.player;
    if (slot == null) {
      slot = p.buffs.findIndex((buff) => buff.id === 0);
      if (slot < 0) {
        toast('44 个增益槽位都已占用，请先编辑或清空一个槽位。', 'error');
        return;
      }
    }
    if (!Number.isInteger(slot) || slot < 0 || slot >= p.buffs.length) return;
    modalState = { type: 'buff', slot };
    renderModal();
  }

  function renderBuffModal() {
    const p = state.player;
    const slot = modalState.slot;
    const buff = p.buffs[slot];
    const initialId = buff.id;
    const initialSeconds = buff.id !== 0 ? Math.max(1, Math.round(buff.timeTicks / 60)) : 1800;
    const options = p.buffs.map((b, i) => `<option value="${i}" ${i === slot ? 'selected' : ''}>槽位 ${String(i + 1).padStart(2, '0')}${b.id !== 0 ? ` · ${esc(buffName(b.id))} #${b.id}` : ' · 空'}</option>`).join('');
    return `<div class="modal-backdrop">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="buff-modal-title">
        <div class="modal-head"><div><h2 class="modal-title" id="buff-modal-title">编辑药水增益</h2><p class="modal-sub">增益槽位 ${slot + 1} / 44 · 也可以直接填写任意增益 ID</p></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
        <form data-form="buff-modal" novalidate>
          <div class="form-grid">
            <div class="field full"><label for="buff-slot">选择槽位</label><select class="select" id="buff-slot" data-buff-slot>${options}</select><p class="hint">切换槽位会载入该槽位当前保存的内容。</p></div>
            <div class="field full"><label for="buff-potion-select">药水增益 <span>快捷选择</span></label><select class="select" id="buff-potion-select" data-buff-preset>${potionBuffOptions(initialId)}</select><p class="hint">选择名称后自动填入增益 ID 和默认剩余时间（30 分钟 = 1800 秒），仍可手动调整。</p></div>
            <div class="field"><label for="buff-id">增益 ID <span>0 表示清空</span></label><input class="input mono" id="buff-id" type="number" inputmode="numeric" min="0" max="9999" value="${initialId}"></div>
            <div class="field"><label for="buff-seconds">剩余时间 <span>秒</span></label><input class="input mono" id="buff-seconds" type="number" inputmode="numeric" min="1" max="1000000" value="${initialSeconds}" ${initialId === 0 ? 'disabled' : ''}><p class="hint" id="buff-seconds-hint">${initialId === 0 ? '填入非零增益 ID 后可设置时间。' : '保存时会乘以 60 转为 ticks。'}</p></div>
            <div class="field full"><span class="field-label">当前增益名称与效果</span><div class="buff-name-preview" id="buff-id-preview">${buffPreviewHtml(initialId)}</div></div>
          </div>
          <div class="modal-foot"><button class="btn btn-danger btn-sm" type="button" data-action="modal-clear">${icon('trash')}清空此槽位</button><span class="push"></span><button class="btn btn-ghost" type="button" data-action="modal-close">取消</button><button class="btn btn-primary" type="submit">确定</button></div>
        </form>
      </section>
    </div>`;
  }

  function openBuffList(slot) {
    const p = state.player;
    if (slot == null) {
      slot = p.buffs.findIndex((buff) => buff.id === 0);
      if (slot < 0) {
        toast('44 个增益槽位都已占用，请先编辑或清空一个槽位。', 'error');
        return;
      }
    }
    if (!Number.isInteger(slot) || slot < 0 || slot >= p.buffs.length) return;
    modalState = { type: 'buffList', slot, query: '', sort: 'id' };
    renderModal();
  }

  function renderBuffPickerResults() {
    const m = modalState;
    if (!m || m.type !== 'buffList') return;
    const root = document.getElementById('buff-picker-results');
    if (!root) return;
    const query = String(m.query || '').trim().toLowerCase();
    const ids = BUFF_IDS.filter((id) => {
      if (!query) return true;
      const info = buffInfo(id);
      return String(id) === query || (info && String(info.name || '').toLowerCase().includes(query));
    });
    ids.sort((a, b) => m.sort === 'name'
      ? String(buffName(a)).localeCompare(String(buffName(b)), 'zh-Hans-CN') || a - b
      : a - b);
    const count = document.getElementById('buff-picker-count');
    if (count) count.textContent = `${ids.length} 项`;
    root.innerHTML = ids.length
      ? ids.map((id) => `<button type="button" class="buff-pick-item" data-action="choose-buff" data-id="${id}">
          <span class="buff-pick-icon">${buffIconHtml(id) || icon('sparkles')}</span>
          <span class="buff-pick-name">${esc(buffName(id))}</span>
          <span class="buff-pick-id">#${id}</span>
        </button>`).join('')
      : '<div class="buff-pick-empty">没有匹配的增益</div>';
  }

  function renderBuffListModal() {
    const m = modalState;
    if (!m || m.type !== 'buffList') return '';
    return `<div class="modal-backdrop"><section class="modal buff-picker-modal" role="dialog" aria-modal="true" aria-labelledby="buff-list-title">
      <div class="modal-head"><div><h2 class="modal-title" id="buff-list-title">全增益列表</h2><p class="modal-sub">槽位 ${m.slot + 1} / 44 · <span id="buff-picker-count">0 项</span></p></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
      <div class="buff-picker-tools">
        <input id="buff-picker-search" class="input" type="search" placeholder="搜索增益名称或 ID" value="${esc(m.query || '')}" autocomplete="off" spellcheck="false">
        <select id="buff-picker-sort" class="select" aria-label="排序方式"><option value="id" ${m.sort !== 'name' ? 'selected' : ''}>按 ID</option><option value="name" ${m.sort === 'name' ? 'selected' : ''}>按名称</option></select>
      </div>
      <div class="buff-pick-grid" id="buff-picker-results"></div>
      <div class="modal-foot"><span class="push"></span><button class="btn btn-ghost" type="button" data-action="modal-close">取消</button></div>
    </section></div>`;
  }

  function renderConfirm() {
    const c = confirmState;
    return `<div class="modal-backdrop"><section class="modal confirm" role="alertdialog" aria-modal="true" aria-labelledby="confirm-title">
      <div class="modal-head"><div><h2 class="modal-title" id="confirm-title">${esc(c.title)}</h2></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
      <p class="confirm-text">${esc(c.text)}</p>
      <div class="modal-foot"><span class="push"></span><button type="button" class="btn btn-ghost" data-action="confirm-cancel">取消</button><button type="button" class="btn ${c.danger ? 'btn-danger' : 'btn-primary'}" data-action="confirm-ok">${esc(c.okLabel)}</button></div>
    </section></div>`;
  }

  function openSettingChoice(key) {
    const s = state.settings || {};
    let title, desc, options, current;
    if (key === 'use_mode') {
      title = '使用方式';
      desc = '选择应用如何访问存档文件。';
      current = s.useMode;
      options = [
        { value: 'auto', title: '自动模式', desc: '优先按读写模式访问；Shizuku 不可用时回退到已选择的手动目录。' },
        { value: 'manualOnly', title: '仅手动确认', desc: '忽略 Shizuku，始终使用系统文件夹选择器。' }
      ];
    } else {
      title = '应用主题';
      desc = '选择 Terraria Editor 的界面明暗主题。';
      current = s.theme;
      options = [
        { value: 'system', title: '跟随系统', desc: '随设备浅色/深色模式自动切换。' },
        { value: 'light', title: '浅色', desc: '始终使用浅色界面。' },
        { value: 'dark', title: '深色', desc: '始终使用深色界面。' }
      ];
    }
    modalState = { type: 'choice', key, title, desc, options, current };
    renderModal();
  }

  function renderChoiceModal() {
    const m = modalState;
    return `<div class="modal-backdrop"><section class="modal choice-modal" role="dialog" aria-modal="true" aria-labelledby="choice-title">
      <div class="modal-head"><div><h2 class="modal-title" id="choice-title">${esc(m.title)}</h2><p class="modal-sub">${esc(m.desc)}</p></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
      <div class="setting-options">${m.options.map((option) => `<button class="setting-option ${m.current === option.value ? 'selected' : ''}" data-action="choose-option" data-value="${option.value}">
        <span class="option-radio" aria-hidden="true"></span>
        <span class="option-copy"><span class="option-title">${esc(option.title)}</span><span class="option-desc">${esc(option.desc)}</span></span>
        ${m.current === option.value ? `<span class="option-check">${icon('check')}</span>` : ''}
      </button>`).join('')}</div>
      <div class="modal-foot"><span class="push"></span><button class="btn btn-ghost" type="button" data-action="modal-close">取消</button></div>
    </section></div>`;
  }

  function renderEmptyModal() {
    const s = state.settings || {};
    const sh = s.shizuku || {};
    const home = state.home || {};
    const actions = [];
    if (!sh.installed) {
      actions.push(`<button class="btn btn-soft" type="button" data-action="open-shizuku-app">${icon('folder')}获取 Shizuku</button>`);
    } else if (!sh.binderAlive) {
      actions.push(`<button class="btn btn-soft" type="button" data-action="open-shizuku-app">${icon('folder')}打开并启动 Shizuku</button>`);
    } else if (!sh.authorized) {
      actions.push(`<button class="btn btn-soft" type="button" data-action="request-shizuku-permission">${icon('shield')}授权 Shizuku</button>`);
    }
    actions.push(`<button class="btn btn-ghost" type="button" data-action="choose-folder">${icon('archive')}选择手动存档目录</button>`);
    actions.push(`<button class="btn btn-ghost" type="button" data-action="pick-single-file">${icon('file')}直接选择 .plr 文件</button>`);
    return `<div class="modal-backdrop"><section class="modal empty-modal" role="dialog" aria-modal="true" aria-labelledby="empty-title">
      <div class="modal-head"><div><h2 class="modal-title" id="empty-title">为什么没有找到存档？</h2><p class="modal-sub">当前只扫描玩家存档（.plr），不会显示或编辑世界文件（.wld）。</p></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
      <div class="empty-reason">${icon('info')}<span>${esc(home.reason || '尚未找到可编辑的玩家存档。')}</span></div>
      <div class="reason-status">
        <div><span>当前方式</span><b>${esc(s.useMode === 'manualOnly' ? '仅手动确认' : '自动模式')}</b></div>
        <div><span>读写模式</span><b>${esc(s.rwMode === 'manual' ? '手动选择' : 'Shizuku')}</b></div>
        <div><span>Shizuku</span><b>${esc(sh.status || '检测中')}</b></div>
        <div><span>扫描位置</span><b>${esc(home.pathLabel || s.gameDir || '')}</b></div>
      </div>
      <div class="empty-actions">${actions.join('')}</div>
      <div class="modal-foot"><span class="push"></span><button class="btn btn-primary" type="button" data-action="refresh-files">${icon('refresh')}重新扫描</button></div>
    </section></div>`;
  }

  function openSaveNameModal(suggestedName, directory) {
    modalState = { type: 'saveName', suggestedName: suggestedName || 'player-edited.plr', directory: directory || '' };
    renderModal();
  }

  function renderSaveNameModal() {
    const m = modalState;
    return `<div class="modal-backdrop"><section class="modal" role="dialog" aria-modal="true" aria-labelledby="save-name-title">
      <div class="modal-head"><div><h2 class="modal-title" id="save-name-title">保存到游戏存档目录</h2><p class="modal-sub">通过 Shizuku 写入原存档所在目录。${m.directory ? `目标目录：${esc(m.directory)}` : ''}</p></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
      <form data-form="save-shizuku" novalidate>
        <div class="field"><label for="save-name">文件名 <span>以 .plr 结尾</span></label><input class="input" id="save-name" type="text" maxlength="120" value="${esc(m.suggestedName)}" autocomplete="off" spellcheck="false"></div>
        <div class="callout gold" style="margin-top:14px">${icon('info')}<span>建议使用新文件名以保留原存档。若覆盖已有文件，会再次向你确认。保存前请确保已关闭游戏。</span></div>
        <div class="modal-foot"><span class="push"></span><button class="btn btn-ghost" type="button" data-action="modal-close">取消</button><button class="btn btn-primary" type="submit">确定</button></div>
      </form>
    </section></div>`;
  }

  function renderVitalsModal() {
    const st = state.player.stats;
    return `<div class="modal-backdrop"><section class="modal vitals-modal" role="dialog" aria-modal="true" aria-labelledby="vitals-modal-title">
      <div class="modal-head"><div><h2 class="modal-title" id="vitals-modal-title">生命与魔力</h2><p class="modal-sub">编辑当前值与上限。修改先进入内存，点击“保存”后才会写入。</p></div><button type="button" class="modal-close" data-action="modal-close" aria-label="关闭">${icon('x')}</button></div>
      <form data-form="vitals-modal" novalidate>
        <div class="vitals-modal-grid">
          <div class="vital-edit-block hp">
            <div class="vital-edit-title">${spriteImg(29, 'vital-item-sprite') || icon('heart')}<span>生命值</span><span class="vital-edit-range">1 – 500</span></div>
            <div class="form-grid">
              <div class="field"><label for="modal-vital-life">当前生命 <span>1 – 500</span></label><input class="input mono" id="modal-vital-life" type="number" inputmode="numeric" min="1" max="500" value="${st.life}"></div>
              <div class="field"><label for="modal-vital-life-max">最大生命 <span>1 – 500</span></label><input class="input mono" id="modal-vital-life-max" type="number" inputmode="numeric" min="1" max="500" value="${st.lifeMax}"></div>
            </div>
          </div>
          <div class="vital-edit-block mp">
            <div class="vital-edit-title">${spriteImg(109, 'vital-item-sprite') || icon('drop')}<span>魔力值</span><span class="vital-edit-range">0 – 200</span></div>
            <div class="form-grid">
              <div class="field"><label for="modal-vital-mana">当前魔力 <span>0 – 200</span></label><input class="input mono" id="modal-vital-mana" type="number" inputmode="numeric" min="0" max="200" value="${st.mana}"></div>
              <div class="field"><label for="modal-vital-mana-max">最大魔力 <span>0 – 200</span></label><input class="input mono" id="modal-vital-mana-max" type="number" inputmode="numeric" min="0" max="200" value="${st.manaMax}"></div>
            </div>
          </div>
        </div>
        <div class="callout" style="margin-top:14px">${icon('info')}<span>生命值最小为 1、最大为 500；魔力值最小为 0、最大为 200。当前生命/魔力不能超过对应的最大值。</span></div>
        <div class="modal-foot"><span class="push"></span><button class="btn btn-ghost" type="button" data-action="modal-close">取消</button><button class="btn btn-primary" type="submit">确定</button></div>
      </form>
    </section></div>`;
  }

  function renderModal() {
    const root = document.getElementById('modal-root');
    if (!root) return;
    if (confirmState) {
      root.innerHTML = renderConfirm();
    } else if (modalState && modalState.type === 'item') {
      root.innerHTML = renderItemModal();
    } else if (modalState && modalState.type === 'buff') {
      root.innerHTML = renderBuffModal();
    } else if (modalState && modalState.type === 'buffList') {
      root.innerHTML = renderBuffListModal();
      renderBuffPickerResults();
    } else if (modalState && modalState.type === 'choice') {
      root.innerHTML = renderChoiceModal();
    } else if (modalState && modalState.type === 'empty') {
      root.innerHTML = renderEmptyModal();
    } else if (modalState && modalState.type === 'saveName') {
      root.innerHTML = renderSaveNameModal();
    } else if (modalState && modalState.type === 'vitals') {
      root.innerHTML = renderVitalsModal();
    } else {
      root.innerHTML = '';
    }
  }

  function openPrefixPicker() {
    if (!modalState || modalState.type !== 'item') return;
    const hidden = document.getElementById('modal-item-prefix');
    const current = hidden ? Number(hidden.value || 0) : 0;
    prefixPicker = { currentId: current };
    renderPrefixPicker();
  }

  function closePrefixPicker() {
    prefixPicker = null;
    const root = document.getElementById('prefix-picker-root');
    if (root) root.innerHTML = '';
  }

  function selectPrefix(id) {
    const value = Number(id) || 0;
    const hidden = document.getElementById('modal-item-prefix');
    if (hidden) hidden.value = String(value);
    const trigger = document.getElementById('prefix-picker-trigger');
    if (trigger) trigger.innerHTML = `<span>${esc(prefixDisplayName(value))}</span>${icon('chevronRight')}`;
    closePrefixPicker();
  }

  function renderPrefixPicker() {
    const root = document.getElementById('prefix-picker-root');
    if (!root) return;
    if (!prefixPicker) { root.innerHTML = ''; return; }
    const currentId = prefixPicker.currentId;
    const idInput = document.getElementById('modal-item-id');
    const selectedItemId = idInput ? Number(idInput.value || 0) : 0;
    const selectedItemName = selectedItemId > 0 ? itemInfo(selectedItemId).name : '空槽位';
    const option = (id, stat = '') => `<button type="button" class="prefix-option ${currentId === id ? 'selected' : ''}" data-action="choose-prefix" data-prefix="${id}"><span class="prefix-option-name">${esc(prefixDisplayName(id))}</span>${stat ? `<small>${esc(stat)}</small>` : ''}${currentId === id ? `<span class="prefix-check">${icon('check')}</span>` : ''}</button>`;
    const noneRow = `<div class="prefix-none-row">${option(0)}</div>`;
    const weaponSections = WEAPON_PREFIX_GROUPS.map((group) => `<div class="prefix-group">
        <div class="prefix-group-title">${esc(group.label)}</div>
        <div class="prefix-grid">${group.ids.map((id) => option(id)).join('')}</div>
      </div>`).join('');
    const accessorySections = ACCESSORY_PREFIX_GROUPS.map((group) => `<div class="prefix-group">
        <div class="prefix-group-title">饰品 - ${esc(group.label)}</div>
        <div class="prefix-grid">${group.ids.map((id, i) => option(id, group.stats[i])).join('')}</div>
      </div>`).join('');
    root.innerHTML = `<div class="prefix-overlay">
      <section class="modal prefix-modal" role="dialog" aria-modal="true" aria-labelledby="prefix-picker-title">
        <div class="modal-head"><div><h2 class="modal-title" id="prefix-picker-title">修饰词列表</h2><p class="modal-sub">${esc(selectedItemName)} · 当前：${esc(prefixDisplayName(currentId))}</p></div><button type="button" class="modal-close" data-action="close-prefix-picker" aria-label="关闭">${icon('x')}</button></div>
        <div class="prefix-picker-body">${noneRow}${weaponSections}${accessorySections}</div>
        <div class="modal-foot"><span class="push"></span><button class="btn btn-ghost" type="button" data-action="close-prefix-picker">取消</button></div>
      </section>
    </div>`;
  }

  function updateItemDraftPreview() {
    if (!modalState || modalState.type !== 'item') return;
    const idEl = document.getElementById('modal-item-id');
    const stackEl = document.getElementById('modal-item-stack');
    const orb = document.getElementById('modal-preview-orb');
    const nameEl = document.getElementById('modal-preview-name');
    const idLine = document.getElementById('modal-preview-id');
    const hintEl = document.getElementById('modal-stack-hint');
    if (!idEl || !stackEl || !orb || !nameEl || !idLine) return;
    const raw = idEl.value.trim();
    const id = Number(raw);
    const valid = raw !== '' && Number.isInteger(id) && id >= 0 && id <= MAX_ITEM_ID;
    const info = valid && id > 0 ? itemInfo(id) : null;
    if (valid && id > 0 && spriteUrl(id)) {
      orb.classList.add('has-sprite');
      orb.innerHTML = spriteImg(id, 'preview-sprite');
    } else {
      orb.classList.remove('has-sprite');
      orb.textContent = valid ? (id === 0 ? '—' : String(id)) : '—';
    }
    if (!valid) {
      nameEl.textContent = '等待输入物品 ID';
      idLine.textContent = `请输入 0 – ${MAX_ITEM_ID}`;
    } else if (id === 0) {
      nameEl.textContent = '空槽位';
      idLine.textContent = '确认后将清空这个槽位';
    } else {
      nameEl.textContent = info.name;
      idLine.textContent = `物品 ID ${id} · 堆叠上限 ${Math.max(1, info.maxStack || 9999)}`;
    }
    const maxStack = info ? Math.max(1, info.maxStack || 9999) : 9999;
    stackEl.max = String(maxStack);
    stackEl.disabled = !modalState.hasStack || id === 0;
    if (!modalState.hasStack) {
      stackEl.value = id > 0 ? '1' : '0';
    } else if ((!Number.isFinite(Number(stackEl.value)) || Number(stackEl.value) < 1) && id > 0) {
      stackEl.value = '1';
    }
    if (hintEl) {
      hintEl.textContent = modalState.hasStack ? `不能超过该物品的堆叠上限${info ? `（${maxStack}）` : ''}。` : '此槽位的数量固定为 1，不单独存储。';
    }
  }

  function renderItemSearchResults(query) {
    const box = document.getElementById('item-search-results');
    if (!box) return;
    const q = String(query || '').trim().toLowerCase();
    if (!q) {
      box.innerHTML = '';
      return;
    }
    const results = [];
    const seen = new Set();
    const push = (id) => {
      if (seen.has(id) || results.length >= 24) return;
      seen.add(id);
      results.push(id);
    };
    if (/^\d+$/.test(q)) {
      const numeric = Number(q);
      if (ITEM_BY_ID.has(numeric)) push(numeric);
      for (const [id] of CAT.items) {
        if (String(id).startsWith(q)) push(id);
        if (results.length >= 24) break;
      }
    }
    if (results.length < 24) {
      for (const [id, name] of CAT.items) {
        if (name.toLowerCase().includes(q)) push(id);
        if (results.length >= 24) break;
      }
    }
    if (results.length === 0) {
      box.innerHTML = '<div class="search-empty">没有找到匹配物品。可以换一个关键词，或直接填写数字 ID。</div>';
      return;
    }
    box.innerHTML = results.map((id) => `<button type="button" class="search-result" data-action="pick-item" data-id="${id}"><span class="search-result-main"><span class="search-sprite-box">${spriteImg(id, 'search-sprite')}</span><b>${esc(itemName(id))}</b></span><span>#${id}</span></button>`).join('');
  }

  function saveItemModal() {
    if (!modalState || modalState.type !== 'item') return;
    const m = modalState;
    const rawId = document.getElementById('modal-item-id').value.trim();
    const id = Number(rawId);
    if (rawId === '' || !Number.isInteger(id) || id < 0 || id > MAX_ITEM_ID) {
      toast(`物品 ID 必须是 0 到 ${MAX_ITEM_ID} 的整数。`, 'error');
      return;
    }
    const prefixRaw = document.getElementById('modal-item-prefix').value;
    const prefix = Number(prefixRaw);
    if (!Number.isInteger(prefix) || prefix < 0 || prefix > MAX_PREFIX_ID) {
      toast('修饰词选择无效，请重新选择。', 'error');
      return;
    }
    const favToggle = document.getElementById('modal-item-fav-toggle');
    const fav = !!(m.favSupported && favToggle && favToggle.classList.contains('is-fav'));
    const payload = { section: m.section, index: m.index, id, stack: 0, prefix, fav };
    if (m.loadout != null) payload.loadout = m.loadout;
    if (id !== 0) {
      let stack = 1;
      if (m.hasStack) {
        const rawStack = document.getElementById('modal-item-stack').value.trim();
        stack = Number(rawStack);
        const maxStack = Math.max(1, itemInfo(id).maxStack || 9999);
        if (rawStack === '' || !Number.isInteger(stack) || stack < 1 || stack > maxStack) {
          toast(`数量必须是 1 到 ${maxStack} 的整数。`, 'error');
          return;
        }
      }
      payload.stack = stack;
      payload.prefix = prefix;
    }
    applyUpdate('item', payload, id === 0 ? '槽位已清空' : '物品已更新', { closeModal: true });
  }

  function updateBuffPreview(id) {
    const preview = document.getElementById('buff-id-preview');
    if (preview) preview.innerHTML = buffPreviewHtml(id);
    const select = document.getElementById('buff-potion-select');
    if (select) {
      const value = String(Number(id));
      const found = [...select.options].some((option) => option.value === value && value !== '0');
      select.value = found ? value : '';
    }
  }

  function saveBuffModal() {
    if (!modalState || modalState.type !== 'buff') return;
    const slot = modalState.slot;
    const id = Number(document.getElementById('buff-id').value);
    if (!Number.isInteger(id) || id < 0 || id > 9999) {
      toast('增益 ID 必须是 0 到 9999 的整数。', 'error');
      return;
    }
    if (id === 0) {
      applyUpdate('buff', { slot, id: 0, seconds: 0 }, '增益槽位已清空', { closeModal: true });
      return;
    }
    const seconds = Number(document.getElementById('buff-seconds').value);
    if (!Number.isInteger(seconds) || seconds < 1 || seconds > 1000000) {
      toast('剩余时间必须是 1 到 1,000,000 的整数秒。', 'error');
      return;
    }
    applyUpdate('buff', { slot, id, seconds }, '增益已更新', { closeModal: true });
  }

  // -------------------------------------------------------------------------
  // Form readers and handlers
  // -------------------------------------------------------------------------

  function readNumber(id) {
    const el = document.getElementById(id);
    if (!el) throw new Error(`找不到输入框：${id}`);
    const raw = String(el.value || '').trim();
    const value = Number(raw);
    if (raw === '' || !Number.isFinite(value)) throw new Error('请填写有效的数字。');
    return value;
  }

  function readInteger(id) {
    const value = readNumber(id);
    if (!Number.isInteger(value)) throw new Error('这里需要填写整数。');
    return value;
  }

  function readText(id) {
    const el = document.getElementById(id);
    if (!el) throw new Error(`找不到输入框：${id}`);
    return String(el.value || '');
  }

  function readFlagsFromDom() {
    const payload = {};
    FLAG_KEYS.forEach((key) => {
      const el = document.getElementById(`flag-${key}`);
      if (!el) throw new Error('永久强化表单不完整。');
      payload[key] = el.checked;
    });
    payload.anglerQuestsFinished = readInteger('flag-angler');
    payload.taxMoney = readInteger('flag-tax');
    payload.golferScoreAccumulated = readInteger('flag-golfer');
    payload.deathsPve = readInteger('flag-deaths-pve');
    payload.deathsPvp = readInteger('flag-deaths-pvp');
    return payload;
  }

  function readAppearanceFromDom() {
    const colors = {};
    COLOR_META.forEach((meta) => {
      const rgb = rgbFromHex(readText(`color-${meta.key}-hex`));
      if (!rgb) throw new Error(`${meta.name}的颜色格式无效，应为 #RRGGBB。`);
      colors[meta.key] = rgb;
    });
    return {
      hairStyle: readInteger('app-hair'),
      hairDye: readInteger('app-hair-dye'),
      skinVariant: readInteger('app-skin'),
      hideMisc: readInteger('app-hide-misc'),
      colors,
      hideVisibleAccessory: state.player.hideVisibleAccessory.map((_, i) => {
        const el = document.getElementById(`hide-vis-${i}`);
        return !!(el && el.checked);
      })
    };
  }

  const COLOR_CSS_VAR = { hair: '--hair', skin: '--skin', eye: '--eye', shirt: '--shirt', undershirt: '--under', pants: '--pants', shoe: '--shoe' };

  function applyPreviewColor(key, hex) {
    const preview = document.getElementById('appearance-preview');
    if (preview && COLOR_CSS_VAR[key]) preview.style.setProperty(COLOR_CSS_VAR[key], hex);
    const index = COLOR_ORDER.indexOf(key);
    const dots = document.querySelectorAll('#palette-row .palette-dot');
    if (index >= 0 && dots[index]) dots[index].style.background = hex;
  }

  function syncVitalLimit(maxId, currentId) {
    const maxEl = document.getElementById(maxId);
    const currentEl = document.getElementById(currentId);
    if (!maxEl || !currentEl) return;
    const value = Number(maxEl.value);
    if (Number.isFinite(value) && value >= 0) currentEl.max = String(value);
  }

  function handleSubmit(event) {
    const form = event.target.closest ? event.target.closest('form[data-form]') : null;
    if (!form) return;
    event.preventDefault();
    try {
      switch (form.dataset.form) {
        case 'identity': {
          const name = readText('id-name').trim();
          if (!name) throw new Error('玩家名不能为空。');
          const selected = form.querySelector('input[name="difficulty"]:checked');
          const difficulty = selected ? Number(selected.value) : 0;
          const team = readInteger('id-team');
          applyUpdate('identity', { name, difficulty, team }, '身份已保存');
          break;
        }
        case 'vitals':
          applyUpdate('vitals', {
            life: readInteger('vital-life'),
            lifeMax: readInteger('vital-life-max'),
            mana: readInteger('vital-mana'),
            manaMax: readInteger('vital-mana-max')
          }, '生命与魔力已保存');
          break;
        case 'playtime': {
          const hours = readNumber('play-hours');
          if (hours < 0 || hours > 100000) throw new Error('游玩时间需在 0 到 100,000 小时之间。');
          const ticks = Math.round(hours * 36000000000);
          applyUpdate('playtime', { ticks }, '游玩时间已保存');
          break;
        }
        case 'flags':
          applyUpdate('flags', readFlagsFromDom(), '永久强化与记录已保存');
          break;
        case 'appearance':
          applyUpdate('appearance', readAppearanceFromDom(), '外观已保存');
          break;
        case 'item-modal':
          saveItemModal();
          break;
        case 'vitals-modal':
          saveVitalsModal();
          break;
        case 'buff-modal':
          saveBuffModal();
          break;
        case 'save-shizuku':
          submitShizukuSave(false);
          break;
        default:
          break;
      }
    } catch (error) {
      toast(error && error.message ? error.message : '输入无效，请检查后重试。', 'error');
    }
  }

  function handleInput(event) {
    const t = event.target;
    if (!t || !t.matches) return;
    if (t.id === 'buff-picker-search' && modalState && modalState.type === 'buffList') {
      modalState.query = t.value;
      renderBuffPickerResults();
      return;
    }
    if (t.matches('[data-color-key]')) {
      const key = t.dataset.colorKey;
      const hex = t.value.toUpperCase();
      const text = document.getElementById(`color-${key}-hex`);
      if (text) text.value = hex;
      applyPreviewColor(key, hex);
      return;
    }
    if (t.matches('[data-hex-key]')) {
      const key = t.dataset.hexKey;
      const rgb = rgbFromHex(t.value);
      if (!rgb) return;
      const hex = hexFromRgb(rgb);
      const picker = document.querySelector(`input[type="color"][data-color-key="${key}"]`);
      if (picker) picker.value = hex;
      t.value = hex.toUpperCase();
      applyPreviewColor(key, hex);
      return;
    }
    if (t.matches('[data-power-float]')) {
      const output = t.closest('.range-wrap')?.querySelector('output');
      if (output) output.textContent = Number(t.value).toFixed(2);
      return;
    }
    if (t.matches('[data-search="item"]')) {
      renderItemSearchResults(t.value);
      return;
    }
    if (t.id === 'modal-item-id') {
      updateItemDraftPreview();
      return;
    }
    if (t.id === 'vital-life-max') { syncVitalLimit('vital-life-max', 'vital-life'); return; }
    if (t.id === 'vital-mana-max') { syncVitalLimit('vital-mana-max', 'vital-mana'); return; }
    if (t.id === 'id-diff-0' || t.id === 'id-diff-1' || t.id === 'id-diff-2' || t.id === 'id-diff-3') {
      /* radio changes are handled by native change event below */
    }
  }

  function handleChange(event) {
    const t = event.target;
    if (!t || !t.matches) return;
    if (t.id === 'buff-picker-sort' && modalState && modalState.type === 'buffList') {
      modalState.sort = t.value === 'name' ? 'name' : 'id';
      renderBuffPickerResults();
      return;
    }
    if (t.closest && t.closest('form[data-form="appearance"]')) {
      try { applyUpdate('appearance', readAppearanceFromDom(), '外观已更新'); }
      catch (error) { toast(error && error.message ? error.message : '输入无效，请检查后重试。', 'error'); }
      return;
    }
    if (t.matches('.onboarding-check')) {
      const index = Number(t.dataset.index);
      if (index >= 0 && index < onboardingChecks.length) onboardingChecks[index] = Boolean(t.checked);
      const start = document.querySelector('[data-action="onboarding-start"]');
      if (start) start.disabled = !onboardingChecks.every(Boolean);
      return;
    }
    if (t.matches('[data-power-bool]')) {
      applyUpdate('power', { id: Number(t.dataset.powerId), enabled: Boolean(t.checked) }, '旅途能力已更新');
      return;
    }
    if (t.matches('[data-power-float]')) {
      applyUpdate('power', { id: Number(t.dataset.powerId), value: Number(t.value) }, '旅途能力已更新');
      return;
    }
    if (t.matches('[data-buff-slot]')) {
      openBuffModal(Number(t.value));
      return;
    }
    if (t.matches('[data-buff-preset]')) {
      const presetId = Number(t.value);
      if (presetId > 0) {
        const idInput = document.getElementById('buff-id');
        const seconds = document.getElementById('buff-seconds');
        if (idInput) idInput.value = String(presetId);
        if (seconds) {
          seconds.disabled = false;
          seconds.value = '1800';
        }
        updateBuffPreview(presetId);
      }
      return;
    }
    if (t.matches('input[name="difficulty"]')) {
      submitIdentityFromDom();
      return;
    }
    if (t.id === 'id-team' || t.id === 'id-name') {
      submitIdentityFromDom();
      return;
    }
    if (t.id === 'buff-id' && modalState && modalState.type === 'buff') {
      const seconds = document.getElementById('buff-seconds');
      if (seconds) {
        seconds.disabled = Number(t.value) === 0;
        if (Number(t.value) !== 0 && (!seconds.value || Number(seconds.value) < 1)) {
          seconds.value = state.player.buffs[modalState.slot].id !== 0
            ? Math.max(1, Math.round(state.player.buffs[modalState.slot].timeTicks / 60)) : 600;
        }
      }
      updateBuffPreview(Number(t.value));
    }
  }

  function doLeaveEditor() {
    if (state.loaded && state.meta && state.meta.dirty) {
      const reset = nativeCall('resetUnsaved');
      if (!reset || !reset.ok) {
        toast((reset && reset.error) || '无法丢弃未保存的修改。', 'error');
        return;
      }
    }
    const result = nativeCall('closeFile');
    if (!result || !result.ok) { toast((result && result.error) || '无法返回存档列表。', 'error'); return; }
    state = result.state;
    // Re-scan the on-disk save folder after leaving so the list reflects the
    // last saved bytes, never the discarded in-memory edits.
    const refreshed = nativeCall('refreshFiles');
    if (refreshed && refreshed.ok) state = refreshed.state;
    modalState = null;
    confirmState = null;
    screen = 'home';
    activeTab = 'overview';
    invSub = 'main';
    equipSub = 'loadout-0';
    bankSub = 'bank1';
    pendingNotice = null;
    render();
    window.scrollTo({ top: 0, behavior: 'auto' });
  }

  function requestLeaveEditor() {
    if (state.loaded && state.meta && state.meta.dirty) {
      askConfirm('离开编辑器？', '当前角色有尚未保存的修改。返回存档列表会丢弃这些修改。', '放弃并返回', doLeaveEditor, true);
    } else {
      doLeaveEditor();
    }
  }

  function submitShizukuSave(overwrite) {
    const input = document.getElementById('save-name');
    if (!input) return;
    const name = input.value.trim();
    if (!name) { toast('请输入文件名。', 'error'); return; }
    const result = nativeCall('saveShizukuAs', name, !!overwrite);
    if (result && result.ok) {
      state = result.state;
      modalState = null;
      confirmState = null;
      render();
      toast('已保存 · ' + (state.meta && state.meta.fileName ? state.meta.fileName : name));
    } else if (result && result.exists) {
      if (modalState && modalState.type === 'saveName') modalState.suggestedName = name;
      askConfirm('覆盖已有文件？', `目标目录中已经存在「${name}」。覆盖后旧内容将无法恢复，确定继续吗？`, '覆盖保存', () => submitShizukuSave(true), true);
    } else {
      toast((result && result.error) || '保存失败。', 'error');
    }
  }

  function saveVitalsModal() {
    const life = readInteger('modal-vital-life');
    const lifeMax = readInteger('modal-vital-life-max');
    const mana = readInteger('modal-vital-mana');
    const manaMax = readInteger('modal-vital-mana-max');
    if (life < 1 || life > 500) throw new Error('当前生命必须在 1 到 500 之间。');
    if (lifeMax < 1 || lifeMax > 500) throw new Error('最大生命必须在 1 到 500 之间。');
    if (mana < 0 || mana > 200) throw new Error('当前魔力必须在 0 到 200 之间。');
    if (manaMax < 0 || manaMax > 200) throw new Error('最大魔力必须在 0 到 200 之间。');
    if (life > lifeMax) throw new Error('当前生命不能超过最大生命。');
    if (mana > manaMax) throw new Error('当前魔力不能超过最大魔力。');
    applyUpdate('vitals', { life, lifeMax, mana, manaMax }, '生命与魔力已更新', { closeModal: true });
  }

  function handleClick(event) {
    if (event.target && event.target.classList && event.target.classList.contains('modal-backdrop')) {
      closeModal();
      return;
    }
    if (event.target && event.target.classList && event.target.classList.contains('prefix-overlay')) {
      closePrefixPicker();
      return;
    }
    const actionEl = event.target.closest ? event.target.closest('[data-action]') : null;
    if (!actionEl) return;
    const action = actionEl.dataset.action;
    switch (action) {
      case 'onboarding-start':
        if (!onboardingChecks.every(Boolean)) { toast('请先勾选全部要求。', 'error'); break; }
        onboardingStep = 1;
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      case 'onboarding-back':
        if (onboardingStep > 0) onboardingStep -= 1;
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      case 'onboarding-next':
        if (onboardingStep === 1) onboardingStep = 2;
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      case 'onboarding-select-volume':
        render();
        break;
      case 'onboarding-select-mode':
        onboardingMode = actionEl.dataset.value || '';
        render();
        break;
      case 'onboarding-finish': {
        const chosen = onboardingAuthOptions().find((mode) => mode.enabled && mode.value === onboardingMode);
        if (!chosen) { toast('请选择当前设备支持的读写模式。', 'error'); break; }
        const result = nativeCall('completeOnboarding', chosen.nativeMode);
        if (!result || !result.ok) { toast((result && result.error) || '无法保存引导设置。', 'error'); break; }
        state = result.state || state;
        screen = onboardingModeSwitch ? 'settings' : 'home';
        onboardingModeSwitch = false;
        onboardingStep = 0;
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      }
      case 'open-settings':
        modalState = null;
        confirmState = null;
        screen = 'settings';
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      case 'settings-back':
        screen = 'home';
        modalState = null;
        confirmState = null;
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      case 'refresh-files': {
        const result = nativeCall('refreshFiles');
        if (!result || !result.ok) { toast((result && result.error) || '刷新失败。', 'error'); break; }
        state = result.state;
        modalState = null;
        confirmState = null;
        render();
        toast('已刷新存档列表');
        break;
      }
      case 'choose-folder':
        if (!hasNative()) { toast('请在 Android 应用内打开编辑器。', 'error'); break; }
        try { window.TerrariaNative.chooseSaveFolder(); } catch (error) { toast('无法打开文件夹选择器。', 'error'); }
        break;
      case 'explain-empty':
        modalState = { type: 'empty' };
        renderModal();
        break;
      case 'pick-single-file':
        pendingSingleOpen = true;
        pendingNotice = 'open';
        modalState = null;
        confirmState = null;
        renderModal();
        if (!hasNative()) { pendingSingleOpen = false; pendingNotice = null; toast('请在 Android 应用内打开编辑器。', 'error'); break; }
        try { window.TerrariaNative.openFile(); } catch (error) { pendingSingleOpen = false; pendingNotice = null; toast('无法打开文件选择器。', 'error'); }
        break;
      case 'open-file': {
        const open = () => {
          pendingSingleOpen = true;
          pendingNotice = 'open';
          if (!hasNative()) { pendingSingleOpen = false; pendingNotice = null; toast('请在 Android 应用内打开编辑器。', 'error'); return; }
          try { window.TerrariaNative.openFile(); } catch (error) { pendingSingleOpen = false; pendingNotice = null; toast('无法打开文件选择器。', 'error'); }
        };
        open();
        break;
      }
      case 'open-save': {
        const result = nativeCall('openListedFile', actionEl.dataset.key || '');
        if (!result || !result.ok) { toast((result && result.error) || '无法打开这个文件。', 'error'); break; }
        state = result.state;
        modalState = null;
        confirmState = null;
        screen = 'editor';
        activeTab = 'overview';
        invSub = 'main';
        equipSub = 'loadout-0';
        bankSub = 'bank1';
        pendingSingleOpen = false;
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      }
      case 'leave-editor':
        requestLeaveEditor();
        break;
      case 'open-setting':
        if ((actionEl.dataset.key || 'theme') === 'rw_mode') {
          onboardingModeSwitch = true;
          onboardingChecks = [false, false, false, false];
          onboardingMode = '';
          onboardingStep = 0;
          screen = 'onboarding';
          modalState = null;
          confirmState = null;
          render();
          window.scrollTo({ top: 0, behavior: 'auto' });
        } else {
          openSettingChoice(actionEl.dataset.key || 'theme');
        }
        break;
      case 'choose-option': {
        const result = nativeCall('setSetting', modalState && modalState.key, actionEl.dataset.value || '');
        if (!result || !result.ok) { toast((result && result.error) || '保存设置失败。', 'error'); break; }
        state = result.state;
        modalState = null;
        confirmState = null;
        applyTheme();
        render();
        toast('设置已保存');
        break;
      }
      case 'fix-shizuku': {
        const sh = (state.settings && state.settings.shizuku) || {};
        if (sh.binderAlive) {
          const result = nativeCall('requestShizukuPermission');
          if (result && result.ok) toast('已发送 Shizuku 授权请求，请在弹窗中允许。');
          else toast((result && result.error) || '无法请求授权。', 'error');
        } else {
          try { window.TerrariaNative.openShizukuApp(); } catch (error) { toast('无法打开 Shizuku。', 'error'); }
        }
        break;
      }
      case 'request-shizuku-permission': {
        const result = nativeCall('requestShizukuPermission');
        if (result && result.ok) toast('已发送 Shizuku 授权请求，请在弹窗中允许。');
        else toast((result && result.error) || '无法请求授权。', 'error');
        break;
      }
      case 'open-shizuku-app':
        try { window.TerrariaNative.openShizukuApp(); } catch (error) { toast('无法打开 Shizuku。', 'error'); }
        break;
      case 'open-github':
        try { if (hasNative() && window.TerrariaNative.openGithub) window.TerrariaNative.openGithub(); } catch (error) { toast('无法打开 GitHub。', 'error'); }
        break;
      case 'overwrite-save': {
        if (!state.loaded) { toast('请先打开一个存档。', 'error'); break; }
        if (!state.meta || !state.meta.dirty) { toast('当前没有未保存的修改。'); break; }
        const fileName = state.meta.fileName || 'player.plr';
        modalState = null;
        askConfirm('覆盖当前存档？', `将把修改直接写回「${fileName}」。原文件会被替换且无法恢复，建议先确认游戏已关闭。`, '覆盖保存', () => {
          const result = nativeCall('overwriteSave');
          if (!result || !result.ok) { toast((result && result.error) || '覆盖保存失败。', 'error'); return; }
          state = result.state;
          modalState = null;
          confirmState = null;
          applyTheme();
          render();
          toast('已覆盖保存 · ' + (state.meta && state.meta.fileName ? state.meta.fileName : fileName));
        }, true);
        break;
      }
      case 'save-as': {
        if (!state.loaded) { toast('请先打开一个存档。', 'error'); break; }
        const result = nativeCall('saveAs');
        if (!result || !result.ok) { toast((result && result.error) || '无法开始保存。', 'error'); break; }
        if (result.needName) {
          pendingNotice = null;
          openSaveNameModal(result.suggestedName, result.directory);
        } else {
          pendingNotice = 'save';
        }
        break;
      }
      case 'reset-unsaved': {
        if (!state.loaded) break;
        if (!state.meta.dirty) { toast('当前没有未保存的修改。'); break; }
        askConfirm('撤销未保存修改？', '角色将恢复到最近一次载入或另存后的状态，当前尚未保存的修改会全部丢失。', '撤销修改', () => {
          const result = nativeCall('resetUnsaved');
          if (!result || !result.ok) { toast((result && result.error) || '无法撤销修改。', 'error'); return; }
          state = result.state;
          modalState = null;
          confirmState = null;
          render();
          toast('已撤销未保存修改');
        }, true);
        break;
      }
      case 'set-tab':
        activeTab = actionEl.dataset.tab || 'overview';
        if (activeTab === 'equipment') equipSub = 'loadout-0';
        closeModal();
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        break;
      case 'set-inv-sub': invSub = actionEl.dataset.sub || 'main'; render(); break;
      case 'set-equip-sub': equipSub = actionEl.dataset.sub || 'loadout-0'; render(); break;
      case 'set-bank-sub': bankSub = actionEl.dataset.sub || 'bank1'; render(); break;
      case 'open-item': openItemModal(actionEl.dataset.section, Number(actionEl.dataset.index), actionEl.dataset.loadout != null ? Number(actionEl.dataset.loadout) : undefined); break;
      case 'open-buff': openBuffModal(Number(actionEl.dataset.slot)); break;
      case 'add-buff': openBuffList(); break;
      case 'pick-buff-slot': openBuffList(Number(actionEl.dataset.slot)); break;
      case 'open-buff-list': openBuffList(); break;
      case 'choose-buff': {
        if (!modalState || modalState.type !== 'buffList') break;
        const chosenId = Number(actionEl.dataset.id);
        if (chosenId > 0) applyUpdate('buff', { slot: modalState.slot, id: chosenId, seconds: 1800 }, `已添加 ${buffName(chosenId)} · 剩余 30 分钟`, { closeModal: true });
        break;
      }
      case 'edit-vitals':
        if (!state.loaded) break;
        modalState = { type: 'vitals' };
        confirmState = null;
        renderModal();
        break;
      case 'open-prefix-picker':
        openPrefixPicker();
        break;
      case 'close-prefix-picker':
        closePrefixPicker();
        break;
      case 'choose-prefix':
        selectPrefix(Number(actionEl.dataset.prefix));
        break;
      case 'clear-prefix':
        selectPrefix(0);
        break;
      case 'modal-close': closeModal(); break;
      case 'modal-clear':
        if (modalState && modalState.type === 'item') {
          const m = modalState;
          const payload = { section: m.section, index: m.index, id: 0, stack: 0, prefix: 0, fav: false };
          if (m.loadout != null) payload.loadout = m.loadout;
          applyUpdate('item', payload, '槽位已清空', { closeModal: true });
        } else if (modalState && modalState.type === 'buff') {
          applyUpdate('buff', { slot: modalState.slot, id: 0, seconds: 0 }, '增益槽位已清空', { closeModal: true });
        }
        break;
      case 'confirm-cancel':
      case 'confirm-close': closeModal(); break;
      case 'confirm-ok': {
        const pending = confirmState;
        if (!pending) break;
        confirmState = null;
        renderModal();
        if (typeof pending.callback === 'function') pending.callback();
        break;
      }
      case 'pick-item': {
        const id = Number(actionEl.dataset.id);
        const idInput = document.getElementById('modal-item-id');
        if (!idInput) break;
        idInput.value = String(id);
        updateItemDraftPreview();
        const search = document.getElementById('modal-search');
        const results = document.getElementById('item-search-results');
        if (search) search.value = '';
        if (results) results.innerHTML = '';
        break;
      }
      case 'toggle-flag': toggleFlag(actionEl.dataset.key); break;
      case 'toggle-item-fav': {
        const on = !actionEl.classList.contains('is-fav');
        actionEl.classList.toggle('is-fav', on);
        actionEl.setAttribute('aria-pressed', String(on));
        actionEl.setAttribute('title', on ? '取消收藏' : '收藏这个物品');
        break;
      }
      case 'preset': {
        const preset = actionEl.dataset.preset;
        if (preset === 'heal') {
          applyUpdate('preset', { id: 'heal' }, '生命与魔力已回满');
        } else if (preset === 'unlockAll') {
          askConfirm('开启全部永久强化？', '将把恶魔之心、火把神赐福、全部永久强化道具、撒旦军队与超级矿车标记设为完成/启用。该操作不会调整生命上限或背包。', '全部开启', () => {
            applyUpdate('preset', { id: 'unlockAll' }, '永久强化已全部开启');
          });
        }
        break;
      }
      case 'fill-vitals': {
        const lifeMax = document.getElementById('vital-life-max');
        const manaMax = document.getElementById('vital-mana-max');
        const life = document.getElementById('vital-life');
        const mana = document.getElementById('vital-mana');
        if (life && lifeMax) life.value = lifeMax.value;
        if (mana && manaMax) mana.value = manaMax.value;
        syncVitalLimit('vital-life-max', 'vital-life');
        syncVitalLimit('vital-mana-max', 'vital-mana');
        toast('已填入最大值，点击“保存状态”后才会写入。');
        break;
      }
      default: break;
    }
  }

  function handleKeydown(event) {
    if (event.key === 'Escape' && prefixPicker) {
      closePrefixPicker();
      return;
    }
    if (event.key === 'Escape' && (modalState || confirmState)) {
      closeModal();
    }
  }

  // -------------------------------------------------------------------------
  // Native callbacks + boot
  // -------------------------------------------------------------------------

  window.__onNativeState = function (stateText) {
    try {
      const next = JSON.parse(stateText);
      if (!next || typeof next !== 'object') throw new Error('bad state');
      const wasEditor = screen === 'editor';
      state = next;
      applyTheme();
      closePrefixPicker();
      if (state.loaded) {
        if (screen !== 'settings') screen = 'editor';
        if (pendingNotice === 'open') toast(`已载入「${state.meta.name}」· ${state.meta.fileName}`);
        else if (pendingNotice === 'save') toast(`已保存 · ${state.meta.fileName}`);
        pendingSingleOpen = false;
      } else if (screen === 'editor') {
        screen = 'home';
      }
      modalState = null;
      confirmState = null;
      pendingNotice = null;
      render();
      if (!wasEditor && screen === 'editor') window.scrollTo({ top: 0, behavior: 'auto' });
    } catch (error) {
      pendingNotice = null;
      pendingSingleOpen = false;
      toast('读取编辑器状态失败，请重新打开存档。', 'error');
    }
  };

  window.__onNativeError = function (message) {
    pendingNotice = null;
    pendingSingleOpen = false;
    toast(message || '操作失败。', 'error');
  };

  window.__handleBack = function () {
    if (prefixPicker) {
      closePrefixPicker();
      return true;
    }
    if (confirmState || modalState) {
      closeModal();
      return true;
    }
    if (screen === 'onboarding') {
      if (onboardingStep > 0) {
        onboardingStep -= 1;
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
        return true;
      }
      if (onboardingModeSwitch) {
        onboardingModeSwitch = false;
        screen = 'settings';
        render();
        window.scrollTo({ top: 0, behavior: 'auto' });
      }
      return true;
    }
    if (screen === 'settings') {
      screen = 'home';
      render();
      window.scrollTo({ top: 0, behavior: 'auto' });
      return true;
    }
    if (screen === 'editor') {
      requestLeaveEditor();
      return true;
    }
    return false;
  };

  function boot() {
    document.addEventListener('click', handleClick);
    document.addEventListener('submit', handleSubmit);
    document.addEventListener('input', handleInput);
    document.addEventListener('change', handleChange);
    document.addEventListener('keydown', handleKeydown);
    window.addEventListener('resize', applyResponsiveLayout, { passive: true });
    window.addEventListener('orientationchange', applyResponsiveLayout);
    if (hasNative()) {
      try {
        state = JSON.parse(window.TerrariaNative.getState());
      } catch (error) {
        state = { loaded: false };
        setTimeout(() => toast('无法读取当前状态。', 'error'), 300);
      }
    }
    applyTheme();
    const firstLaunch = !state.loaded && state.settings && !state.settings.onboarded;
    screen = state.loaded ? 'editor' : (firstLaunch ? 'onboarding' : 'home');
    render();
    if (hasNative() && screen !== 'onboarding') {
      setTimeout(() => {
        const result = nativeCall('refreshFiles');
        if (result && result.ok) {
          state = result.state;
          applyTheme();
          if (state.loaded && screen !== 'settings') screen = 'editor';
          render();
        } else if (result && !result.ok && result.error) {
          // Keep the empty state usable; the "分析原因" dialog has the details.
        }
      }, 60);
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();
