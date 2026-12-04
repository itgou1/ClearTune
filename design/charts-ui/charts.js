const imageRoot = '../../app/src/main/res/drawable-nodpi/';
const images = ['radio_cover_listener.webp', 'cleartune_cover_horizon.jpg', 'radio_cover_window.webp',
  'cleartune_cover_orb.jpg', 'cleartune_cover_ribbon.jpg', 'radio_cover_portrait.webp', 'cleartune_cover_portal.jpg'];
const songs = [
  ['风吹过的午后', '林间来信', 0, 232],
  ['日落之后', '岛屿电台', 1, 258],
  ['旧时光收音机', '周末公园', 2, 197],
  ['微光之海', '蓝色房间', 3, 286],
  ['夜航', '无声引力', 4, 216],
  ['晴天来信', '夏日留声', 5, 245],
  ['回声', '回响计划', 6, 191],
  ['桃色月亮', '小满与鲸', 1, 209],
  ['Wave Theory', 'Luna Vale', 3, 247],
  ['Static Bloom', 'Mono Field', 4, 191],
  ['Midnight Signal', 'Echo District', 6, 219],
  ['Garden Radio', 'Sora Reed', 2, 174],
  ['Soft Landing', 'Aster Lake', 1, 225],
  ['When We Met', 'Eva Lane', 0, 251],
  ['北岸来风', '海岸公路', 1, 232],
  ['慢慢靠近', '浅山乐队', 3, 205],
  ['窗边的夏天', '钟晓雨', 2, 234],
  ['白昼尽头', '夏日留声', 5, 232]
];
const sources = ['哔哩哔哩', 'Audius', 'Jamendo', 'ListenBrainz', 'Last.fm'];
const boards = [
  {source:0, title:'热歌榜', art:4, tint:'hue-rotate(64deg) saturate(.72) brightness(1.45)', ids:[0,1,2,3,4,5,6,7]},
  {source:1, title:'趋势榜', art:6, tint:'hue-rotate(-14deg) saturate(1.4) brightness(1.3)', ids:[8,9,10,13,11,12]},
  {source:2, title:'本周热门', art:1, tint:'hue-rotate(-74deg) saturate(.8) brightness(1.15)', ids:[11,12,13,10,8,9]},
  {source:0, title:'二创榜', art:3, tint:'hue-rotate(100deg) saturate(1.6)', ids:[14,15,16,17,1,7]},
  {source:3, title:'全球周榜', art:1, tint:'hue-rotate(-15deg)', ids:[1,8,3,2,11,6,13,4], local:true},
  {source:4, title:'热门单曲', art:6, tint:'hue-rotate(107deg) brightness(1.35)', ids:[10,9,0,5,15,7], local:true},
  {source:2, title:'本月热门', art:3, tint:'hue-rotate(-45deg)', ids:[12,11,9,8,13,10]},
  {source:-1, title:'从喜欢出发', art:3, tint:'none', ids:[3,15,2,1,4,0,6], local:true}
];
const library = new Set(boards.at(-1).ids);
const privateBoard = boards.length - 1;
const byId = id => document.getElementById(id);
const cover = index => imageRoot + images[index];
const formatTime = seconds => Math.floor(seconds / 60) + ':' + String(seconds % 60).padStart(2,'0');
function icon(name) {
  const fill = ['Play','Pause','SkipBack','SkipForward'].includes(name) ? 'fill' : '';
  return `<svg aria-hidden="true" class="${fill}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${symbols[name]}</svg>`;
}
function button(action, label, content, style='icon') {
  return `<button class="${style}" data-action="${action}" aria-label="${label}" title="${label}">${content}</button>`;
}
function poster(board, action) {
  const art = `<img alt="" src="${cover(board.art)}" style="filter:${board.tint}">`;
  const label = `<small>${sources[board.source]}</small><strong>${board.title}</strong>`;
  const match = action && board.local ? '<span class="matchLabel">多源匹配</span>' : '';
  return `<div class="poster source-${board.source}">${art}${label}${match}${action ? button(action,'播放'+board.title,icon('Play'),'round') : ''}</div>`;
}
function songCopy(id, note=songs[id][1]) {
  const [title, , art] = songs[id];
  return `<img alt="" src="${cover(art)}"><span class="copy"><strong>${title}</strong><small>${note}</small></span>`;
}
const localName = '私人曲库';
const modeLabels = ['顺序播放','列表循环','单曲循环','随机播放'];
const modeIcons = ['ListOrdered','Repeat','Repeat1','Shuffle'];
function origin(index) {
  const board = boards[index];
  return index===privateBoard ? '私人推荐' : sources[board.source] + ' · ' + board.title;
}
function row(action, name, glyph, note='', end=icon('ChevronRight')) {
  const copy = `<span class="copy"><strong>${name}</strong>${note?'<small>'+note+'</small>':''}</span>`;
  return button(action,name,icon(glyph)+copy+end,'setting');
}
function toggle(action, name, enabled, note='') {
  return `<button class="switchRow" role="switch" aria-label="${name}" aria-checked="${enabled}" data-action="${action}">
    <span class="copy"><strong>${name}</strong>${note?'<small>'+note+'</small>':''}</span><i></i></button>`;
}
function group(title, content) {
  return `<h3 class="groupName">${title}</h3><div class="panel">${content}</div>`;
}
function item(action,label,glyph,tail='') {
  return button(action,label,icon(glyph)+label+(tail?`<span class="sourceName">${tail}</span>`:''),'sheetAction');
}
function flip(set,value) {
  if (set.has(value)) set.delete(value);
  else set.add(value);
}
class Preview {
  constructor(screen,index=0,dark=false) {
    this.el = document.createElement('section');
    this.el.className = 'phone' + (dark?' dark':'');
    document.querySelector('main').append(this.el);
    this.screen = screen;
    this.index = index;
    this.filter = -1;
    this.enabled = new Set(sources.keys());
    this.visible = true;
    this.providers = new Set([0,1,2]);
    this.order = [0,1,2];
    this.automatic = true;
    this.remember = true;
    this.chosenSource = new Map();
    this.sessionSource = new Map();
    this.history = [];
    if (screen!=='home') this.history.push({screen:'home',index:privateBoard,scroll:0});
    if (['detail','player','manage','priority','queue'].includes(screen)) this.history.push({screen:'list',index:0,scroll:0});
    if (screen==='priority') this.history.push({screen:'manage',index:0,scroll:0});
    if (screen==='player' || screen==='queue') this.history.push({screen:'detail',index,scroll:0});
    if (screen==='queue') this.history.push({screen:'player',index,scroll:0});
    this.queue = this.queueFor(['home','mine','list','manage','priority','preferences'].includes(screen)?privateBoard:index);
    this.pos = 0;
    this.playing = ['player','queue','detail'].includes(screen);
    this.seconds = 78;
    this.mode = 0;
    this.likes = new Set();
    this.playlists = ['通勤路上','周末午后','循环播放'];
    this.saved = new Set();
    this.lyrics = false;
    this.preset = 0;
    this.el.addEventListener('click', e=>{
      const control = e.target.closest('[data-action]');
      if (control) this.act(control.dataset.action);
    });
    this.el.addEventListener('input', e=>{
      this.seconds = Number(e.target.value);
      e.target.style.setProperty('--seek', this.seconds / e.target.max * 100 + '%');
      this.el.querySelector('.elapsed').textContent = formatTime(this.seconds);
    });
    this.el.addEventListener('wheel', e=>{
      const filters = e.target.closest('.filters');
      if (filters && e.deltaY && !e.deltaX) {
        filters.scrollLeft += e.deltaY;
        e.preventDefault();
      }
    }, {passive:false});
    this.el.addEventListener('keydown', e=>{
      if (e.key === 'Escape') this.act(this.sheet?'close':'back');
    });
    this.render();
  }
  optionsFor(index,id) {
    const options = library.has(id) ? [localName] : [];
    if (index===privateBoard || !this.visible) return options;
    for (const provider of this.order) {
      if (this.providers.has(provider) && boards.some(board=>board.source===provider && board.ids.includes(id))) {
        options.push(sources[provider]);
      }
    }
    return options;
  }
  resolve(index,id) {
    const choices = this.optionsFor(index,id);
    const manual = (this.remember?this.chosenSource:this.sessionSource).get(index+':'+id);
    const preferred = sources[boards[index].source];
    let source = '';
    if (choices.includes(manual)) source = manual;
    else if (choices.includes(preferred)) source = preferred;
    else if (choices.includes(localName)) source = localName;
    else if (this.automatic && id!==13) source = choices[0] || '';
    return {index,id,source};
  }
  queueFor(index) {
    return boards[index].ids.map(id=>this.resolve(index,id)).filter(track=>track.source);
  }
  get current() { return this.queue[this.pos]; }
  get lane() { return this.current.index===privateBoard?'library':'charts'; }
  library() {
    return '<div class="scroll landing"><h1>音乐库</h1>'+this.rows(privateBoard)+'</div>';
  }
  get scroll() { return this.el.querySelector('.scroll')?.scrollTop || 0; }
  navigate(screen,index=this.index) {
    this.history.push({screen:this.screen,index:this.index,scroll:this.scroll});
    this.screen = screen;
    if (screen==='player') this.lyrics = false;
    this.index = index;
    this.sheet = '';
    this.render(0);
  }
  notify(message) {
    this.el.querySelector('.toast')?.remove();
    const toast = document.createElement('div');
    toast.className = 'toast';
    toast.setAttribute('role','status');
    toast.textContent = message;
    this.el.append(toast);
    setTimeout(()=>toast.remove(),2100);
  }
  bar(title, action, tool, label) {
    return `<div class="top">${button('back','返回',icon('ArrowLeft'))}<h1>${title}</h1>${action?button(action,label,icon(tool)):''}</div>`;
  }
  navigation() {
    const tabs = [['home','首页','House'],['search','搜索','Search'],['library','音乐库','LibraryBig'],['mine','我的','UserRound']];
    return '<div class="bottomNav">'+tabs.map(([key,name,symbol])=>button('tab:'+key,name,'<span>'+icon(symbol)+'</span>'+name,key===this.screen?'selected':'')).join('')+'</div>';
  }
  home() {
    const mosaic = [0,1,3,4].map(art=>`<img alt="" src="${cover(art)}">`).join('');
    const hero = `<div class="discoverHero"><div><h2>发现音乐</h2><p>从喜欢出发，遇见新歌</p>
      <div class="links">${button('private','私人推荐','私人推荐','accent')}${button('discover','排行榜','排行榜'+icon('ChevronRight'),'accent')}</div></div>
      <div class="mosaic">${mosaic}</div></div>`;
    const scene = (action,name,description,art)=>button(action,name,`<strong>${name}</strong><small>${description}</small><img src="${cover(art)}" alt="">`,'scene');
    const albums = [3,1,2,4].map(id=>button('album:'+id,songs[id][0],`<img alt="" src="${cover(songs[id][2])}"><b>${songs[id][0]}</b><small>${songs[id][1]}</small>`,'album')).join('');
    return `<div class="scroll landing"><h1>今天听什么</h1>${hero}
      <div class="pair">${scene('all:'+privateBoard,'常听精选','重温熟悉的旋律',4)}${scene('radio','网络电台','收听直播电台',2)}</div>
      <h2>最近添加</h2><div class="albums">${albums}</div></div>`;
  }
  mine() {
    return `<div class="top mine"><h1>我的</h1>${button('preferences','设置',icon('Settings'))}</div><div class="scroll">
      <div class="pair profiles">${button('profile','听歌画像',icon('AudioLines')+'听歌画像','scene')}${button('liked','我喜欢的音乐',icon('Heart')+'我喜欢的音乐','scene')}</div>
      ${group('离线与下载',row('downloads','下载管理','Download','已下载 12 首'))}
      ${group('我的歌单',this.playlists.map((list,i)=>row('playlistView:'+i,list,'ListMusic')).join(''))}</div>`;
  }
  preferences() {
    return this.bar('设置') + `<div class="scroll">
      ${group('服务器与账号',row('account','已连接 Navidrome','CloudCheck','清晨 · 私人音乐库'))}
      ${group('外观',row('theme','主题','Palette','跟随系统'))}
      ${group('发现音乐',row('manage','排行榜与音源','ChartNoAxesColumn',this.visible?'已显示 '+this.enabled.size+' 个平台':'已关闭'))}
      ${group('播放与音质',row('volume','音量平衡','Volume2','自动')+row('quality','移动网络音质','SlidersHorizontal','原始音质')+row('eq','均衡器','AudioLines'))}
      ${group('下载与缓存',row('downloads','下载管理','Download'))}</div>`;
  }
  manage() {
    const platforms = sources.map((name,i)=>{
      const summary = boards.filter(b=>b.source===i).map(b=>b.title).join('、');
      return toggle('source:'+i,name,this.enabled.has(i),summary);
    }).join('');
    const count = this.providers.size;
    const master = toggle('master','启用第三方排行榜',this.visible,'开启后可访问所选平台');
    return this.bar('排行榜与音源') + `<div class="scroll settingsPage">
      <div class="panel">${master}</div>
      ${this.visible ? group('展示的榜单',platforms)+group('播放',row('priority','播放音源与顺序','Headphones','私人曲库与 '+count+' 个在线音源'))+
        '<p class="caption">隐藏榜单只影响发现页。在线取流请在「播放音源与顺序」中设置。</p>' :
        '<p class="caption">已停止外部榜单刷新和新的在线取流。已保存的设置会在下次开启时恢复。</p>'}
      ${row('help','了解可用操作','CircleHelp')}</div>`;
  }
  priority() {
    const list = this.order.map((id,i)=>{
      const move = (delta,label,glyph)=>button('moveProvider:'+id+':'+delta,label+sources[id],icon(glyph));
      return `<div class="provider">${toggle('provider:'+id,sources[id],this.providers.has(id))}
          <div class="move">${i?move(-1,'上移','ArrowUp'):'<span></span>'}${i<2?move(1,'下移','ArrowDown'):''}</div></div>`;
    }).join('');
    return this.bar('播放音源与顺序')+`<div class="scroll settingsPage">
      <div class="panel">${toggle('automatic','自动查找其他音源',this.automatic,'仅自动选择同一录音')}
      ${toggle('remember','记住手动选择',this.remember,'仅在本机当前账号生效')}</div>
      ${group('查找顺序','<div class="fixedSource">'+icon('LibraryBig')+'私人曲库 <small>优先匹配</small></div>'+list)}
      <p class="caption">自带音频的榜单优先播放原版本。缺少音频时先匹配私人曲库，再按上方顺序查找。关闭的音源不再用于新播放。</p>
      ${button('resetOrder','恢复默认顺序','恢复默认顺序','resetLink')}</div>`;
  }
  discovery() {
    const listing = this.screen==='list';
    const tabs = ['私人推荐','排行榜'].map((label,i)=>button(i?'list':'private',label,label,listing===Boolean(i)?'chosen':'')).join('');
    const top = this.bar('发现音乐','manage','SlidersHorizontal','排行榜与音源') + `<div class="tabs">${tabs}</div>`;
    if (!listing) {
      return top + `<div class="scroll"><div class="shelf"><div class="row"><div><h2>从喜欢出发</h2><p>因为你喜欢蓝色房间</p>
        ${button('all:'+privateBoard,'播放这组',icon('Play')+'播放这组','primary')}</div><img alt="" src="${cover(3)}"></div></div>
        <h3 class="sectionTitle">换个口味</h3>${this.rows(privateBoard)}</div>`;
    }
    if (!this.visible || !this.enabled.size) {
      const text = this.visible?'选择要在发现页展示的平台':'开启后可查看第三方榜单，并按你的设置查找音频。';
      return top+this.empty('ChartNoAxesColumn',this.visible?'暂无展示的榜单':'开启音乐排行榜',text,'manage','管理排行榜');
    }
    const filters = ['全部',...sources].map((label,i)=>{
      if (i && !this.enabled.has(i-1)) return '';
      return button('filter:'+(i-1),label,label,this.filter===i-1?'chosen':'');
    }).join('');
    const cards = boards.map((board,i)=>{
      if (!this.enabled.has(board.source) || (this.filter!==-1 && this.filter!==board.source)) return '';
      const tracks = board.ids.slice(0,3).map((id,j)=>`<div><b>${j+1}</b><span>${songs[id][0]}</span></div>`).join('');
      return `<div class="board" data-action="detail:${i}">${poster(board,'all:'+i)}${button('detail:'+i,origin(i),tracks,'preview')}</div>`;
    }).join('');
    return top + `<div class="filters">${filters}</div><div class="scroll">${cards}</div>`;
  }
  empty(symbol,title,description,action,label) {
    return `<div class="scroll"><div class="blank">${icon(symbol)}<h2>${title}</h2><p>${description}</p>${button(action,label,label,'primary')}</div></div>`;
  }
  rows(index) {
    return boards[index].ids.map((id,i)=>{
      const track = this.resolve(index,id);
      const active = this.current.index===index && this.current.id===id && this.current.source===track.source;
      const [title,artist,,duration] = songs[id];
      const rank = active && this.playing ? icon('AudioLines') : i+1;
      const note = index===privateBoard ? artist : artist+' · '+(track.source||'待选音源');
      const content = `<span class="rank r${i+1}">${rank}</span>${songCopy(id,note)}<span class="time">${track.source?formatTime(duration):'选择'}</span>`;
      return `<div class="track ${active?'active':''} ${track.source?'':'pending'}">${button('track:'+id,title,content,'open')}${button('more:'+id,title+'的更多操作',icon('EllipsisVertical'))}</div>`;
    }).join('');
  }
  detail() {
    const board = boards[this.index];
    const count = this.queueFor(this.index).length;
    const top = this.bar('排行榜','refresh','RefreshCw','刷新榜单');
    if (this.offline) return top+this.empty('CloudOff','榜单加载失败','连接恢复后可重新加载，当前播放队列已保留。','refresh','重新加载');
    const summary = `共 ${board.ids.length} 首 · ${this.updated===this.index?'刚刚更新':'今天 09:30 更新'}`;
    const tools = count ? button('all:'+this.index,'播放全部',icon('Play')+'播放全部','primary')+button('shuffle','随机播放',icon('Shuffle')+'随机播放','secondary') :
      button('manage','管理音源','管理音源','primary');
    return top + `<div class="scroll">
      <div class="hero">${poster(board)}<div><p class="source">${sources[board.source]}</p><h2>${board.title}</h2><p>${summary}</p></div></div>
      <div class="tools">${tools}</div>
      <div class="meta">${count} 首可播放${count<board.ids.length?' · 连播时跳过待选歌曲':''}${button('help','可用操作',icon('CircleHelp')+'可用操作','explain')}</div>
      ${this.rows(this.index)}</div>`;
  }
  queuePage() {
    const mode = modeLabels[this.mode];
    const rows = this.queue.map((track,i)=>{
      const active = this.pos===i;
      const marker = active ? icon('AudioLines') : i+1;
      const content = `<span class="rank">${marker}</span>${songCopy(track.id,songs[track.id][1]+' · '+track.source)}`;
      return `<div class="track ${active?'active':''}">${button('pick:'+i,songs[track.id][0],content,'open')}${button('qmore:'+i,'队列操作',icon('EllipsisVertical'))}</div>`;
    }).join('');
    return this.bar('播放队列','mode',modeIcons[this.mode],mode)+`<div class="meta queueMeta">${origin(this.current.index)} · ${this.queue.length} 首 · ${mode}</div>
      <div class="scroll queueList">${rows}</div>`;
  }
  unavailable(label,glyph,reason) {
    return `<button class="icon disabled" aria-label="${label}，${reason}" aria-disabled="true" title="${reason}" data-action="why:${glyph}">${icon(glyph)}</button>`;
  }
  mini() {
    const {id} = this.current;
    const [title, artist, art, duration] = songs[id];
    const copy = `<img alt="" src="${cover(art)}"><span class="copy"><strong>${this.playing?'正在播放':'已暂停'} · ${title}</strong><small>${artist}</small></span>`;
    return `<div class="mini row" style="--progress:${this.seconds/duration*100}%">
      ${button('player','展开播放器',copy,'compact')}
      ${button('toggle',this.playing?'暂停':'播放',icon(this.playing?'Pause':'Play'),'round')}</div>`;
  }
  player() {
    const {id} = this.current;
    const [title,artist,art,duration] = songs[id];
    const local = this.current.source===localName;
    const liked = local && this.likes.has(id);
    const artwork = this.lyrics ? '<span class="noLyrics">暂无歌词</span>' :
      `<img class="art" src="${cover(art)}" alt="${title}封面">`;
    return `<div class="top playerTop">${button('back','返回',icon('ArrowLeft'))}
      <div class="centerTitle">${this.lyrics?'歌词':'正在播放'}</div>${button('queue','播放队列',icon('ListMusic'))}</div>
      <div class="now">
        ${local ? button('lyrics',this.lyrics?'显示封面':'显示歌词',artwork,'artArea') : `<div class="artArea">${artwork}</div>`}
        <div class="row metadata">
          <div class="copy"><h2>${title}</h2><p class="artist">${artist}${this.current.index===privateBoard?'':' · '+this.current.source}</p></div>
          ${local?button('favorite',liked?'取消喜欢':'喜欢',icon('Heart'),liked?'icon liked':'icon'):this.unavailable('喜欢','Heart','仅私人曲库版本可喜欢')}
        </div>
        <input class="seek" aria-label="播放进度" type="range" min="0" max="${duration}" value="${this.seconds}" style="--seek:${this.seconds/duration*100}%">
        <div class="timestamps"><span class="elapsed">${formatTime(this.seconds)}</span>${formatTime(duration)}</div>
        <div class="controls">
          ${button('prev','上一首',icon('SkipBack'))}
          ${button('toggle',this.playing?'暂停':'播放',icon(this.playing?'Pause':'Play'),'round')}
          ${button('next','下一首',icon('SkipForward'))}
        </div>
        <div class="row playerActions">
          ${local?button('lyrics','歌词',icon('MessageSquareText'),this.lyrics?'icon selected':'icon'):this.unavailable('歌词','MessageSquareText','当前音源没有歌词')}
          ${button('eq','均衡器',icon('AudioLines'))}
          ${button('more:'+id,'更多操作',icon('Ellipsis'))}
        </div>
      </div>`;
  }
  moreMenu() {
    const {id,index,source} = this.selected;
    const local = source===localName;
    const player = this.screen==='player';
    const queued = this.screen==='queue';
    const liked = this.likes.has(id);
    let body = `<div class="sheetTitle">${songCopy(id,songs[id][1]+' · '+(source||'待选音源'))}</div>`;
    if (local) {
      body += item('playlist','添加到歌单','ListPlus');
      if (!player) body += item('likeSelected',liked?'取消喜欢':'喜欢','Heart');
    }
    if (source && !player && (index===privateBoard?'library':'charts')===this.lane && (!queued || this.queueIndex!==this.pos)) {
      body += item('insert','下一首播放','ListStart');
      if (!queued) body += item('append','加入播放队列','ListEnd');
    }
    if (index!==privateBoard) {
      body += item('audio',source?'切换音源':'选择音源','Headphones',source);
      if (player || queued) body += item('origin:'+index,'查看榜单','ChartNoAxesColumn',origin(index));
    }
    if (local && !queued) {
      if (player) body += item('album:'+id,'查看专辑','Album')+item('artist','查看艺术家','Mic2');
      body += item('download','下载','Download')+item('share','分享歌曲','Share2')+item('tag','音乐标签','Tag');
    }
    if (queued) {
      if (this.queueIndex>0) body += item('move:-1','上移','ArrowUp');
      if (this.queueIndex<this.queue.length-1) body += item('move:1','下移','ArrowDown');
      if (this.queue.length>1) body += item('remove','从队列移除','Trash2');
    }
    body += item('info','歌曲详情','Info');
    if (!local) body += button('help','可用操作说明',icon('CircleHelp')+'喜欢和添加到歌单仅适用于私人曲库版本','reason');
    return body;
  }
  overlay() {
    if (!this.sheet) return '';
    const head = title=>`<div class="sheetTitle"><h3>${title}</h3>${button('close','关闭',icon('X'))}</div>`;
    let body = '';
    const target = this.selected || this.current;
    const {id,index,source} = target;
    const summary = `<div class="sheetTitle">${songCopy(id,origin(index))}</div>`;
    switch (this.sheet) {
      case 'help':
        body = head('榜单歌曲可用操作') +
          '<div class="guidance"><h3>榜单队列</h3><p>在播放器点上一曲或下一曲，或在队列中点选歌曲，会保留当前顺序和播放模式。</p>'+
          '<h3>第三方音频</h3><p>可以播放、排队、切换音源和使用均衡器。进度拖动取决于音频流。喜欢、加歌单、下载、分享、音乐标签和曲库歌词均关闭。</p>'+
          '<h3>私人曲库版本</h3><p>确认匹配后可喜欢、添加到歌单。下载、分享和标签编辑沿用服务器权限。</p>'+
          '<h3>待选音源</h3><p>点歌曲选择版本。连播时跳过，原排名保留。</p></div>';
        break;
      case 'more': body = this.moreMenu(); break;
      case 'audio': {
        this.audioOptions = this.optionsFor(index,id);
        body = head(source?'切换音源':'选择音源') + summary;
        if (!source && this.audioOptions.length) body += '<p class="caption">请核对版本，选择后开始播放。</p>';
        body += this.audioOptions.map((name,i)=>{
          const local = name===localName;
          const note = local ? '可喜欢、加入歌单' : (id===13?'现场版 · 需手动确认':'仅在线播放');
          return row('audioPick:'+i,name,local?'LibraryBig':'Headphones',note,name===source?icon('Check'):'');
        }).join('');
        if (!this.audioOptions.length) body += '<p class="caption">没有可用版本。请检查已开启的播放音源。</p>';
        body += item('match','重新查找','RefreshCw') + item('manage','管理音源','SlidersHorizontal');
        break;
      }
      case 'eq':
        body = head('均衡器') + ['标准','流行','摇滚','古典'].map((name,i)=>
          button('preset:'+i,name,name+(this.preset===i?icon('Check'):''),'sheetAction')).join('');
        break;
      case 'playlist':
        body = head('添加到歌单')+summary+this.playlists.map((name,i)=>item('save:'+i,name,'ListMusic',this.saved.has(i+':'+id)?'已添加':'')).join('');
        break;
      case 'info':
        body = head('歌曲详情')+summary+`<p class="hint">歌手　${songs[id][1]}<br>时长　${formatTime(songs[id][3])}<br>音源　${source||'待选音源'}<br>来源　${origin(index)}</p>`;
        break;
      case 'mode': body = head('播放方式')+modeLabels.map((name,i)=>item('setMode:'+i,name,modeIcons[i],this.mode===i?'当前':'')).join(''); break;
    }
    return button('close','收起面板','','dim')+`<div class="sheet" role="dialog" aria-label="操作面板"><div class="handle"></div>${body}</div>`;
  }
  render(offset=this.scroll) {
    const player = this.screen==='player';
    const root = ['home','mine','library'].includes(this.screen);
    const board = boards[this.index];
    this.el.classList.toggle('playerScreen',player);
    const wash = this.screen==='detail' ? `<div class="wash"><img alt="" src="${cover(board.art)}" style="filter:blur(36px) ${board.tint}"></div>` : '';
    const pages = {home:this.home, mine:this.mine, library:this.library, player:this.player, preferences:this.preferences, manage:this.manage,
      priority:this.priority, queue:this.queuePage, detail:this.detail, list:this.discovery, private:this.discovery};
    this.el.innerHTML = wash+`<div class="status">9:41<div>${icon('Signal')}${icon('Wifi')}${icon('BatteryFull')}</div></div>`+
      pages[this.screen].call(this)+(player?'':this.mini())+(root?this.navigation():'')+'<div class="gesture"></div>'+this.overlay();
    const scroll = this.el.querySelector('.scroll');
    if (scroll) scroll.scrollTop = offset;
    const filterButton = this.el.querySelector('.filters .chosen');
    if (filterButton) filterButton.parentElement.scrollLeft = filterButton.offsetLeft - 125;
  }
  play(index,id,shuffle=false) {
    const tracks = this.queueFor(index);
    if (!tracks.length) return this.notify('暂时没有可播放的版本，请选择音源');
    const position = Math.max(0,tracks.findIndex(t=>t.id===id));
    this.queue = tracks;
    this.mode = shuffle?3:0;
    this.pos = shuffle?Math.floor(Math.random()*tracks.length):position;
    this.seconds = 0;
    this.playing = true;
    this.sheet = '';
    this.lyrics = false;
    this.render();
    if (this.screen==='list') this.navigate('detail',index);
  }
  changeSource(value) {
    const {id,index} = this.selected;
    const source = this.audioOptions[value];
    if (!source) return;
    const key = index+':'+id;
    if (this.screen!=='queue') {
      const choices = this.remember ? this.chosenSource : this.sessionSource;
      choices.set(key,source);
    }
    const track = {id,index,source};
    if (this.screen==='queue') this.queue[this.queueIndex] = track;
    else if (this.screen==='player' || (this.current.id===id && this.current.index===index)) this.queue[this.pos] = track;
    else if (this.startAfterPick) {
      this.play(index,id);
    }
    this.lyrics = false;
    this.sheet = '';
    this.render();
    this.notify('已选择'+source);
  }
  changeQueue(key,direction) {
    const current = this.current;
    const from = this.queueIndex;
    const [track] = this.queue.splice(from,1);
    if (key==='move') this.queue.splice(from+direction,0,track);
    if (key==='insert') this.queue.splice(this.queue.indexOf(current)+1,0,track);
    this.pos = this.queue.indexOf(current);
    if (this.pos<0) {
      this.pos = Math.min(from,this.queue.length-1);
      this.seconds = 0;
    }
    this.lyrics = false;
    this.sheet = '';
    this.render();
  }
  selectPosition(pos) {
    const track = this.queue[pos];
    if (track.source!==localName && (!this.visible || !this.providers.has(sources.indexOf(track.source)))) {
      return this.notify('该音源已关闭，请在队列中切换音源');
    }
    this.pos = pos;
    this.seconds = 0;
    this.playing = true;
    this.lyrics = false;
    this.sheet = '';
    this.render();
  }
  act(action) {
    const [key,raw,delta] = action.split(':');
    const value = Number(raw);
    switch (key) {
      case 'back': {
        const last = this.history.pop();
        if (!last) return;
        this.screen = last.screen;
        this.index = last.index;
        this.sheet = '';
        return this.render(last.scroll);
      }
      case 'tab':
        if (!['home','mine','library'].includes(raw)) return this.notify('此入口沿用现有页面');
        this.history = [];
        this.screen = raw;
        if (raw==='library') this.index=privateBoard;
        return this.render(0);
      case 'preferences':
      case 'manage':
      case 'priority':
      case 'queue':
      case 'player': return this.navigate(key);
      case 'discover': return this.navigate('list',0);
      case 'detail':
        this.navigate('detail',value);
        return this.play(value);
      case 'origin': return this.navigate(value===privateBoard?'private':'detail',value);
      case 'private':
      case 'list': {
        const index = key==='private'?privateBoard:0;
        if (this.screen==='home') return this.navigate(key,index);
        this.index = index;
        this.screen = key;
        return this.render(0);
      }
      case 'filter':
        this.filter = value;
        return this.render(0);
      case 'master': this.visible = !this.visible; break;
      case 'source':
        flip(this.enabled,value);
        if (value===this.filter) this.filter=-1;
        break;
      case 'provider': flip(this.providers,value); break;
      case 'automatic': this.automatic = !this.automatic; break;
      case 'remember':
        this.remember = !this.remember;
        this.sessionSource.clear();
        break;
      case 'moveProvider': {
        const from = this.order.indexOf(value);
        this.order.splice(from,1);
        this.order.splice(from+Number(delta),0,value);
        break;
      }
      case 'resetOrder': this.order = [0,1,2]; break;
      case 'refresh':
        this.updated = this.index;
        this.offline = false;
        this.render();
        return this.notify('榜单已更新，当前队列已保留');
      case 'close': this.sheet=''; break;
      case 'why': return this.notify(raw==='Heart'?'切换到私人曲库版本后可喜欢':'当前音源没有可用的歌词');
      case 'favorite':
      case 'likeSelected': {
        const track = key==='favorite'?this.current:this.selected;
        if (track.source!==localName) return;
        flip(this.likes,track.id);
        this.sheet = '';
        this.render();
        return this.notify(this.likes.has(track.id)?'已添加到我喜欢的音乐':'已取消喜欢');
      }
      case 'lyrics':
        if (this.current.source!==localName) return this.notify('当前音源没有可用的歌词');
        this.lyrics = !this.lyrics;
        break;
      case 'eq':
      case 'info':
      case 'mode':
      case 'help': this.sheet=key; break;
      case 'audio':
        this.startAfterPick = !this.selected.source;
        this.sheet = key;
        break;
      case 'preset': this.preset=value; break;
      case 'audioPick': return this.changeSource(value);
      case 'more':
      case 'qmore':
        this.startAfterPick = false;
        this.queueIndex = value;
        if (key==='qmore') this.selected = this.queue[value];
        else if (this.screen==='player') this.selected = this.current;
        else this.selected = this.resolve(this.index,value);
        this.sheet = 'more';
        break;
      case 'playlist':
        if (this.selected.source===localName) this.sheet = key;
        break;
      case 'save':
        if (this.selected.source!==localName) return;
        this.saved.add(value+':'+this.selected.id);
        this.sheet = '';
        this.render();
        return this.notify('已添加到「'+this.playlists[value]+'」');
      case 'match':
        this.render();
        return this.notify(this.audioOptions.length?'已更新可选音源':'没有找到其他版本');
      case 'move':
      case 'remove': return this.changeQueue(key,value);
      case 'insert':
      case 'append':
        if (this.screen==='queue') return this.changeQueue(key);
        if (!this.selected.source) return;
        {
          const lane = this.selected.index===privateBoard?'library':'charts';
          if (lane!==this.lane) return;
          this.queue.splice(key==='insert'?this.pos+1:this.queue.length,0,{...this.selected});
        }
        this.sheet = '';
        this.render();
        return this.notify(key==='insert'?'已设为下一首':'已加入播放队列');
      case 'all': return this.play(value);
      case 'shuffle': return this.play(this.index,undefined,true);
      case 'track': {
        const track = this.resolve(this.index,value);
        if (!track.source) {
          this.selected = track;
          this.startAfterPick = true;
          this.sheet = 'audio';
          break;
        }
        return this.play(this.index,value);
      }
      case 'toggle': this.playing = !this.playing; break;
      case 'setMode': this.mode=value; this.sheet=''; break;
      case 'pick': return this.selectPosition(value);
      case 'prev':
      case 'next': {
        const count = this.queue.length;
        let step = key==='next'?1:-1;
        if (this.mode===3 && step===1) step = 1 + Math.floor(Math.random()*(count-1));
        return this.selectPosition((this.pos+step+count)%count);
      }
      case 'theme':this.el.classList.toggle('dark');return;
      default: return this.notify('沿用 ClearTune 现有功能，原型仅演示排行榜流程');
    }
    this.render();
  }
}
let darkMode = false;
const panes = {
  listening:['① 点击榜单，从第一首播放','② 播放队列仅包含该榜单','③ 点选曲库歌曲，重建队列'],
  entry:['首页','发现音乐','热歌榜'],
  settings:['我的','设置','榜单管理'],
  sources:['音源顺序','多源匹配','选择版本'],
  online:['外部歌曲','曲库歌曲','操作说明'],
  player:['播放器','更多','切换音源'],
  local:['播放器','更多','加入歌单'],
  queue:['播放队列','外部歌曲','曲库歌曲'],
  states:['未开启','加载失败','暂无音源']
};
function selectPane(index) {
  document.querySelectorAll('.phone').forEach((el,i)=>el.classList.toggle('visiblePane',i===index));
  document.querySelectorAll('#panes button').forEach((el,i)=>el.setAttribute('aria-pressed',String(i===index)));
}
function showScenario() {
  const main = document.querySelector('main');
  main.replaceChildren();
  const scenario = byId('scenario').value;
  byId('rules').hidden = scenario!=='rules';
  byId('theme').innerHTML = icon(darkMode?'Sun':'Moon');
  document.querySelectorAll('#scenes button').forEach(el=>el.classList.toggle('active',el.dataset.scene===scenario));
  const view = (screen,index=0,reverse=false)=>new Preview(screen,index,reverse?!darkMode:darkMode);
  switch (scenario) {
    case 'listening': {
      const fromLibrary = () => {
        const demo = view('home',privateBoard);
        demo.play(privateBoard);
        demo.seconds = 84;
        demo.act('detail:0');
        return demo;
      };
      fromLibrary();
      const now = fromLibrary();
      now.act('queue');
      const again = fromLibrary();
      again.act('tab:library');
      again.act('track:'+boards[privateBoard].ids[1]);
      break;
    }
    case 'entry':
      view('home',privateBoard);
      view('list');
      view('detail');
      break;
    case 'settings':
      view('mine',privateBoard);
      view('preferences',privateBoard);
      view('manage');
      break;
    case 'sources': {
      view('priority');
      view('detail',4);
      view('detail',4,true).act('track:13');
      break;
    }
    case 'online':
      view('detail',0).act('more:0');
      view('detail',4).act('more:1');
      view('detail',0,true).act('help');
      break;
    case 'player': {
      view('player');
      view('player').act('more:0');
      const audio = view('player',0,true);
      audio.act('more:0');
      audio.act('audio');
      break;
    }
    case 'local': {
      const local = view('player',4);
      local.act('favorite');
      local.render();
      view('player',4).act('more:1');
      const saved = view('player',4,true);
      saved.act('more:1');
      saved.act('playlist');
      break;
    }
    case 'queue':
      view('queue',4);
      view('queue',4).act('qmore:1');
      view('queue',4,true).act('qmore:2');
      break;
    case 'states': {
      const empty = view('list');
      empty.visible = false;
      empty.render();
      const failed = view('detail');
      failed.offline = true;
      failed.render();
      const missing = view('detail',4,true);
      missing.providers.clear();
      missing.act('track:8');
      break;
    }
  }
  byId('panes').replaceChildren();
  for (const [i,label] of (panes[scenario] || []).entries()) {
    const tab = document.createElement('button');
    tab.textContent = label;
    tab.onclick = ()=>selectPane(i);
    byId('panes').append(tab);
  }
  selectPane(0);
}
for (const option of byId('scenario').options) {
  const tab = document.createElement('button');
  tab.textContent = option.text;
  tab.dataset.scene = option.value;
  tab.onclick = ()=>{
    byId('scenario').value = option.value;
    showScenario();
  };
  byId('scenes').append(tab);
}
byId('scenario').onchange = showScenario;
byId('reset').innerHTML = icon('RotateCcw');
byId('reset').onclick = showScenario;
byId('theme').onclick = ()=>{
  darkMode = !darkMode;
  document.querySelectorAll('.phone').forEach(el=>el.classList.toggle('dark'));
  byId('rules').classList.toggle('darkRules',darkMode);
  byId('theme').innerHTML = icon(darkMode?'Sun':'Moon');
};
showScenario();
