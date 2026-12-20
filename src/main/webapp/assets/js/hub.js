'use strict';
(() => {
  // form入力値をDB登録前に正規化する。サーバーでも同じ検証を行いJS無効時の送信に備える。
  const normalize = value => value.replace(/[！-～]/g, c => String.fromCharCode(c.charCodeAt(0) - 0xFEE0)).replace(/　/g, ' ').trim().replace(/ +/g, ' ');
  const invalid = /[<>"'`\\;&|\p{Cc}\p{Cf}\p{Cs}]|[\u{10000}-\u{10FFFF}]/u;
  function check(input) {
    input.value = normalize(input.value);
    input.setCustomValidity(input.matches('[data-normalize]') && invalid.test(input.value) ? '使用できない記号・改行・制御文字が含まれています。' : '');
    if (input.matches('[data-url]')) {
      const value = input.value;
      input.setCustomValidity(/^(\/[^/]|\/$|https?:\/\/)/i.test(value) && !/[\s\\<>"'`]/.test(value) ? '' : '起動URLは /コンテキストパス/ またはHTTP/HTTPSのURLを指定してください。');
    }
  }
  document.querySelectorAll('[data-normalize],[data-url]').forEach(input => {
    input.addEventListener('blur', () => check(input));
    input.addEventListener('input', () => input.setCustomValidity(''));
  });
  document.querySelectorAll('form').forEach(form => {
    // submit直前に再正規化し、必須・桁数・形式を確認してから保存確認を行う。
    form.addEventListener('submit', event => {
      form.querySelectorAll('[data-normalize],[data-url]').forEach(check);
      if (!form.reportValidity()) { event.preventDefault(); return; }
      let totalSize = 0;
      for (const input of form.querySelectorAll('input[type=file]')) {
        for (const file of input.files) {
          totalSize += file.size;
          if (file.size > 5 * 1024 * 1024 || !['image/png','image/jpeg'].includes(file.type)) {
            event.preventDefault(); alert('画像はPNGまたはJPEG、1枚5MB以内で選択してください。'); return;
          }
        }
      }
      if (totalSize > 34 * 1024 * 1024) { event.preventDefault(); alert('画像の合計を34MB以内にしてください。'); return; }
      if (form.dataset.confirm && !confirm(form.dataset.confirm)) event.preventDefault();
    });
  });
  const menu = document.getElementById('menu-toggle');
  menu?.addEventListener('click', () => {
    const open = document.body.classList.toggle('menu-open');
    menu.setAttribute('aria-expanded', String(open));
  });
  const search = document.getElementById('search-form');
  document.querySelectorAll('[data-category]').forEach(button => button.addEventListener('click', () => {
    document.getElementById('category-value').value = button.dataset.category; search.requestSubmit();
  }));
  document.getElementById('sort')?.addEventListener('change', event => {
    document.getElementById('sort-value').value = event.target.value; search.requestSubmit();
  });
  const key = 'kakuichiHub.favorites.v1';
  let favorites = new Set();
  // localStorageが無効・破損していても一覧を利用できるようにする。
  try { const stored=JSON.parse(localStorage.getItem(key)||'[]'); if(Array.isArray(stored)) favorites=new Set(stored.filter(x=>/^\d+$/.test(x)).map(String)); } catch (_) {}
  const toast = message => {
    const node=document.getElementById('toast'); node.textContent=message; node.classList.add('visible');
    clearTimeout(node.timer); node.timer=setTimeout(()=>node.classList.remove('visible'),3500);
  };
  function updateFavorites() {
    document.querySelectorAll('[data-favorite]').forEach(button => {
      const selected=favorites.has(button.dataset.favorite);
      button.classList.toggle('is-favorite', selected); button.setAttribute('aria-pressed',String(selected));
      button.title=selected?'お気に入りから解除':'お気に入りに登録';
    });
    const grid=document.getElementById('app-grid');
    if(grid?.dataset.favoritesOnly==='true') grid.querySelectorAll('[data-app-id]').forEach(card=>card.hidden=!favorites.has(card.dataset.appId));
    if(grid) {
      const count=[...grid.children].filter(card=>!card.hidden).length;
      document.getElementById('app-count').textContent=`（${count}件）`;
      document.getElementById('empty-state').hidden=count!==0;
    }
  }
  document.querySelectorAll('[data-favorite]').forEach(button => button.addEventListener('click', () => {
    const id=button.dataset.favorite; favorites.has(id)?favorites.delete(id):favorites.add(id);
    try { localStorage.setItem(key,JSON.stringify([...favorites])); toast(favorites.has(id)?'お気に入りに追加しました':'お気に入りから解除しました'); }
    catch (_) { toast('このブラウザでは保存できません。今回の画面のみ反映します。'); }
    updateFavorites();
  }));
  window.addEventListener('storage', event => { if(event.key===key) { try { const data=JSON.parse(event.newValue||'[]'); if(Array.isArray(data)) favorites=new Set(data.map(String)); }catch(_){} updateFavorites(); } });
  updateFavorites();
  const grid=document.getElementById('app-grid');
  function setView(list) {
    grid?.classList.toggle('list-layout',list);
    for(const id of ['grid-view','list-view']) { const button=document.getElementById(id); const selected=(id==='list-view')===list; button?.classList.toggle('selected',selected); button?.setAttribute('aria-pressed',String(selected)); }
    try { localStorage.setItem('kakuichiHub.view',list?'list':'grid'); }catch(_){}
  }
  document.getElementById('grid-view')?.addEventListener('click',()=>setView(false));
  document.getElementById('list-view')?.addEventListener('click',()=>setView(true));
  try { setView(localStorage.getItem('kakuichiHub.view')==='list'); }catch(_){}
  // ダウンロードを妨げず、利用者自身がデスクトップへ配置する手順を表示する。
  const help=document.getElementById('shortcut-help');
  document.querySelectorAll('.shortcut').forEach(link=>link.addEventListener('click',()=>{if(!help.open) help.showModal();}));
  document.getElementById('close-shortcut')?.addEventListener('click',()=>help.close());
})();
