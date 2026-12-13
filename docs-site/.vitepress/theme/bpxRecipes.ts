export type BpxSlotId =
  | 'feed.pipe'
  | 'detail.companion'
  | 'player.track'
  | 'home.lens'
  | 'community.craft'
  | 'theme.skin'

export interface BpxRecipe {
  id: string
  title: string
  slot: BpxSlotId
  slotLabel: string
  mountPreview: string
  format: 'json' | 'js'
  lines: number
  summary: string
  highlights: string[]
  docLink: string
  code: string
}

export const SLOT_META: Record<
  BpxSlotId,
  { label: string; mountLocation: string; contractHint: string }
> = {
  'feed.pipe': {
    label: '推荐流净化与角标 (feed.pipe)',
    mountLocation: '首页推荐 / 热门 / 搜索卡片管线',
    contractHint:
      '可使用纯 JSON 声明 rules（动作支持 hide / fold / badge / rewriteTitle），或编写批处理函数 transformFeed(cards, settings)（预算 ≤ 16ms）。'
  },
  'detail.companion': {
    label: '详情页 AI 与伴侣面板 (detail.companion)',
    mountLocation: '视频简介下方「扩展胶囊」→ 同窗半屏玻璃面板',
    contractHint:
      '导出 async onOpenSheet(ctx, settings, emit)，支持 emit 流式输出 markdown / timestamps（点击直跳秒数）/ kv / actions 结构块。'
  },
  'player.track': {
    label: '播放器时间轴与外挂轨 (player.track)',
    mountLocation: '播放器进度条区间层 / 弹幕混流层 / 字幕菜单',
    contractHint:
      '导出 async loadTracks(ctx, settings)，返回 { segments?, danmaku?, subtitles? } 纯数据轨道，不直接操作播放器实例。'
  },
  'home.lens': {
    label: '首页算法透镜与频道 (home.lens)',
    mountLocation: '首页顶栏透镜切换器 / 可固定平级频道 Tab',
    contractHint:
      'mode="rerank" 导出 rerankCandidates(req, settings) 返回重排分数与推荐签；mode="channel" 导出 loadChannelFeed(query, settings)。'
  },
  'community.craft': {
    label: '评论提炼与弹幕词条 (community.craft)',
    mountLocation: '评论区顶部置顶摘要卡 / 刷屏折叠层',
    contractHint:
      '导出 enhanceComments(snapshot, settings)，返回 { pinnedCard?: { title, timestamps?, summary? }, foldRpids?: number[] }。'
  },
  'theme.skin': {
    label: '三材质光学主题装扮 (theme.skin)',
    mountLocation: '首页顶底栏 / 液态玻璃折射染色 / 进度条游标',
    contractHint:
      '纯 JSON 声明 skin.tokens.{light, dark, liquidGlass}，其中 liquidGlass.tintOpacity 须在 0.08..0.45 之间以保留实时折射采样，且必填 licenseNote。'
  }
}

declare const __BPX_SAMPLES__: Record<string, string>

const recipes: Omit<BpxRecipe, 'code' | 'lines'>[] = [
  {
    id: 'declickbait',
    title: '去标题党与热点刷屏折叠',
    slot: 'feed.pipe',
    slotLabel: 'FeedPipe · 规则快路径',
    mountPreview: '首页推荐卡片标题与右上角毛玻璃角标',
    format: 'json',
    summary: '正则剥离「震惊！」「家人们谁懂」等夸张前缀，温和折叠低赞超短视频，并为 30 分钟以上长视频打上「深度长片」角标。',
    highlights: ['声明式规则', '支持一键改词扫码直装'],
    docLink: '/cookbook/declickbait',
  },
  {
    id: 'ai-summary',
    title: '视频页 AI 省流课代表',
    slot: 'detail.companion',
    slotLabel: 'DetailSheet · 流式玻璃面板',
    mountPreview: '视频简介下方「省流课代表」胶囊 → 半屏玻璃弹窗',
    format: 'js',
    summary: '读取当前视频 CC 字幕，通过用户自配的 DeepSeek 接口流式输出核心要点，点击 [秒数] 芯片直接跳转播放器对应画面。',
    highlights: ['BYOK 自带密钥本地加密保存', 'SSE 逐字流式渲染 + 时间戳直跳'],
    docLink: '/cookbook/ai-summary',
  },
  {
    id: 'external-danmaku',
    title: '弹弹Play 外挂弹幕混流',
    slot: 'player.track',
    slotLabel: 'PlayerTrack · 外挂轨道混流',
    mountPreview: '播放器弹幕层 & 更多菜单轨道开关',
    format: 'js',
    summary: '观看港澳台番剧或冷门生肉时，按视频标题与时长自动匹配第三方公开弹幕池，与原生弹幕轨无缝合流渲染。',
    highlights: ['精确域名白名单隔离', '不触碰 ExoPlayer 线程安全'],
    docLink: '/cookbook/external-danmaku',
  },
  {
    id: 'hidden-gems-lens',
    title: '「冷门宝藏」推荐流透镜',
    slot: 'home.lens',
    slotLabel: 'HomeLens · 算法重排透镜',
    mountPreview: '首页顶栏「透镜切换器」与推荐理由小标签',
    format: 'js',
    summary: '打破信息茧房：自动压低超大体量常看号权重，挖掘点赞/播放比极高的中小 UP 主精品长视频并附上推荐理由。',
    highlights: ['0 网络请求纯本地计算', '顶栏一键切回默认推荐'],
    docLink: '/cookbook/hidden-gems-lens',
  },
  {
    id: 'comment-rep',
    title: '评论区「指路课代表」置顶卡',
    slot: 'community.craft',
    slotLabel: 'CommunityCraft · 社区精炼',
    mountPreview: '评论区首屏顶栏「指路速览卡」+ 刷屏折叠',
    format: 'js',
    summary: '自动识别热评中的时间轴指路（如 02:15 正片开始）并提炼为评论顶栏可跳转卡片，同时温和折叠重复刷屏的抽奖评论。',
    highlights: ['评论指路秒变可点章节', '纯本地毫秒级扫描'],
    docLink: '/cookbook/comment-rep',
  },
  {
    id: 'three-material-skin',
    title: '三材质光学主题装扮（霜樱玻璃）',
    slot: 'theme.skin',
    slotLabel: 'ThemeSkin · 三材质自适应',
    mountPreview: '首页顶底栏氛围 + 液态玻璃折射染色 + 进度条游标',
    format: 'json',
    summary: '严格遵循 MD3 / Miuix / 液态玻璃正交分工：亮暗双色语义适配，开启液态玻璃时自动退让为 0.22 透光折射染色。',
    highlights: ['0 代码纯数据安全包', '液态玻璃实时折射不糊底'],
    docLink: '/cookbook/three-material-skin',
  }
]

export const STARTER_RECIPES: BpxRecipe[] = recipes.map(recipe => {
  const file = recipe.id + '.bpx.' + recipe.format
  const code = __BPX_SAMPLES__[file]
  if (!code) throw new Error('Missing BPX recipe: ' + file)
  return { ...recipe, code, lines: code.split('\n').length }
})

export function buildCapsuleAiPrompt(slot: BpxSlotId, userGoal: string): string {
  const meta = SLOT_META[slot]
  const sample = STARTER_RECIPES.find((r) => r.slot === slot) || STARTER_RECIPES[0]
  const goalText =
    userGoal.trim() || '请在下方样板基础上帮我设计一个实用、简洁且符合规范的扩展'

  return `根据需求生成一个 ${meta.label} 扩展。仅返回完整的 .bpx.${sample.format} 文件内容。
需求：${goalText}
${meta.contractHint}
${sample.format === 'js' ? '使用 BiliPai 接口，只申请必需的权限。' : ''}
参考样例
${sample.code}`
}
