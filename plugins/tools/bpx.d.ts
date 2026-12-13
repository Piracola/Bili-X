interface BpxManifest {
  bpxVersion: 1;
  id: string;
  name: string;
  version: string;
  description: string;
  license?: string;
  licenseNote?: string;
  author: {
    name: string;
    biliMid?: number;
    avatar?: string;
    github?: string;
    bio?: string;
  };
  mounts: Array<{
    slot: 'feed.pipe' | 'detail.companion' | 'player.track' | 'home.lens' | 'community.craft' | 'theme.skin';
    id: string;
    title: string;
    entry?: string;
    mode?: 'rerank' | 'channel';
  }>;
  permissions?: {
    videoContext?: Array<'metadata' | 'subtitles' | 'danmaku' | 'comments' | 'candidates' | 'historySummary'>;
    networkDomains?: string[];
    storage?: boolean;
    externalPlayback?: boolean;
  };
  rules?: Record<string, unknown>[];
  skin?: {
    surfaces?: Array<'HOME_BOTTOM_BAR' | 'HOME_TOP_CHROME' | 'HOME_DRAWER' | 'PROFILE'
      | 'DYNAMIC_PUBLISH' | 'COMMENT_CARD' | 'LOADING_INDICATOR' | 'LIKE_EFFECT' | 'PLAYER_PROGRESS'>;
    tokens?: {
      light?: BpxPalette;
      dark?: BpxPalette;
      liquidGlass?: { surfaceTint?: string; refractionAccent?: string; tintOpacity?: number };
    };
  };
  settings?: Array<
    | { key: string; type: 'switch'; title: string; description?: string; default?: boolean }
    | { key: string; type: 'segment' | 'select'; title: string; description?: string; default?: string; options: Array<{ label: string; value: string }> }
    | { key: string; type: 'slider'; title: string; description?: string; default?: number; min?: number; max?: number; step?: number; unit?: string }
    | { key: string; type: 'text' | 'secret'; title: string; description?: string; default?: string; placeholder?: string; required?: boolean }
    | { key: string; type: 'stringList'; title: string; description?: string; default?: string[] }
  >;
}

interface BpxPalette {
  topAtmosphereTint?: string;
  topForegroundTint?: string;
  bottomBarTrimTint?: string;
  bottomBarIconTint?: string;
  bottomBarSelectedTint?: string;
  seekbarAccent?: string;
}

declare var BPX: {
  manifest: BpxManifest;
  handlers: Record<string, (...args: any[]) => unknown>;
};

// BiliPai Extension 2.0 (.bpx v1) 本地类型定义
declare namespace BiliPai {
  const http: {
    get(url: string, headers?: Record<string, string>): Promise<{ status: number; body: string; headers: Record<string, string> }>;
    post(url: string, body: string, headers?: Record<string, string>): Promise<{ status: number; body: string; headers: Record<string, string> }>;
    streamSse(
      url: string,
      init: { method?: 'GET' | 'POST'; headers?: Record<string, string>; body?: string },
      onEvent: (ev: { event?: string; data: string }) => void | Promise<void>
    ): Promise<void>;
  };
  const crypto: {
    md5(text: string): string;
    sha256(text: string): string;
    hmacSha256(key: string, msg: string): string;
    base64Encode(text: string): string;
    base64Decode(b64: string): string;
  };
  const storage: {
    get(key: string): Promise<string | null>;
    set(key: string, value: string): Promise<void>;
    remove(key: string): Promise<void>;
  };
  function log(level: 'info' | 'warn' | 'error', message: string): void;
}
