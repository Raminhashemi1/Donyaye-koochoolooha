import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
const root = process.cwd();
const assets = path.join(root, 'app/src/main/assets');
const html = fs.readFileSync(path.join(assets, 'index.html'), 'utf8');
if (html.includes('دکمه نصب صدای زبان‌ها') || html.includes('موتور گفتار دستگاه را فعال کنید')) throw new Error('Offline speech UI still asks families to install external TTS data.');
const inlineScripts = [...html.matchAll(/<script\b[^>]*>([\s\S]*?)<\/script>/gi)].map(match => match[1]);
if (inlineScripts.length < 2) throw new Error('Expected application and PWA scripts.');
for (const script of inlineScripts) new Function(script);
const nav = (html.match(/<nav[^>]*>([\s\S]*?)<\/nav>/i) || [])[1] || '';
const tabs = [...nav.matchAll(/onclick="show\('([^']+)'\)"/g)].map(match => match[1]);
const expectedTabs = ['mission','feelings','learn','stories','opposites','grow','hygiene','independence','songs','print','teacher','science','math','language','alphabet','movement','social','safety','art','growth','games','sources','privacy'];
const missingTabs = expectedTabs.filter(tab => !tabs.includes(tab));
if (missingTabs.length) throw new Error('Missing tabs: ' + missingTabs.join(', '));
for (const symbol of ['ageNames','ageWays','indices','currentModule','cleanName','printDocument','clearLocalData','jalaliToGregorian','jalaliInput','syncJalaliInput']) {
  if (!html.includes(symbol)) throw new Error('Missing symbol: ' + symbol);
}
if (/\bsaveProfile\(\);/.test(html)) throw new Error('Profile is overwritten during startup.');
if (!/familyRead\(\);\s*restoreProfile\(\);[\s\S]{0,200}moveProfileToSettings\(\)/.test(html)) throw new Error('Family profile restore or settings relocation is missing.');
for (const marker of ['familyHome','motherPhotoFile','childPhotoFile','familyPhotoConsent','removeFamilyPhoto','family-pair','FAMILY_STORE','function familyRead','window.switchChildProfile','window.saveFamilyPhoto','window.removeFamilyPhoto','window.setFamilyPhotoStyle']) if (!html.includes(marker)) throw new Error('Family profile/photo feature missing: ' + marker);
if (!/littleWorldGrowth_['\"]\+\(\(activeProfile\(\)&&activeProfile\(\)\.growthKey\)\|\|activeChildId\|\|child\)/.test(html)) throw new Error('Growth records are not scoped to the active child profile.');
const observationModules = ['mission','feelings','learn','stories','story','opposites','grow','hygiene','hygienePrint','independence','songs','teacher','science','math','language','alphabet','movement','social','safety','art','games'];
for (const tab of observationModules) {
  if (!html.includes(tab + ":{label:")) throw new Error('Growth observation mapping missing for module: ' + tab);
}
for (const marker of ['function moduleObservationMarkup(tab)', 'window.saveModuleObservation=function(tab)', 'moduleObservationConsent', 'confirmedBy:\'parent-or-educator\'', "source:'module-confirmed'", 'littleWorldGrowth_', 'با همراهی نزدیک یا کمک زیاد', 'ثبت مشاهده تأییدشده']) {
  if (!html.includes(marker)) throw new Error('Parent-confirmed growth observation flow missing: ' + marker);
}
if (!html.includes('با عشق یاد بگیر، با شادی رشد کن!') || !html.includes('همراه خانواده در مسیر یادگیری')) throw new Error('Parent-facing app tagline is missing.');
for (const marker of ['const ageSpecificModuleGuidance=', 'function ageSpecificGuidanceMarkup(tab)', 'data-age-specific-guidance', "if(tab==='learn')", "if(tab==='songs')", "if(tab==='math')"]) {
  if (!html.includes(marker)) throw new Error('Age-specific module content layer missing: ' + marker);
}
for (const moduleName of ['learn','feelings','stories','opposites','grow','hygiene','independence','songs','science','math','language','alphabet','movement','social','safety','art','games','mission']) {
  if (!html.includes(moduleName + ':[')) throw new Error('Age-specific guidance missing for module: ' + moduleName);
}

for (const marker of ["width:100vw;height:100vh;height:100dvh", "p.style.width='100vw';p.style.height='100vh';p.style.height='100dvh'", "p.dataset.pageWidth='viewport';p.dataset.pageHeight='viewport'", "overflow-y:auto", "playModuleSound();","مشاهده با تأیید شما در کارنامه رشد ثبت شد."]) {
  if (!html.includes(marker)) throw new Error('Full-screen module viewport or saved-observation confirmation sound missing: ' + marker);
}


if (html.includes('window.print()')) throw new Error('Use the native-aware printDocument bridge.');
const webManifest = JSON.parse(fs.readFileSync(path.join(assets, 'manifest.webmanifest'), 'utf8'));
for (const icon of webManifest.icons || []) {
  const iconPath = path.join(assets, icon.src.replace(/^\.\//, ''));
  if (!fs.existsSync(iconPath)) throw new Error('Missing icon: ' + icon.src);
}
const serviceWorker = fs.readFileSync(path.join(assets, 'sw.js'), 'utf8');
new Function(serviceWorker);
const androidManifest = fs.readFileSync(path.join(root, 'app/src/main/AndroidManifest.xml'), 'utf8');
const activity = fs.readFileSync(path.join(root, 'app/src/main/java/com/donyayekoochoolooha/MainActivity.java'), 'utf8');
const speechService = fs.readFileSync(path.join(root, 'app/src/main/java/com/donyayekoochoolooha/tts/TinyAvaTtsService.kt'), 'utf8');
for (const marker of ['.MainActivity', 'FileProvider', '@xml/file_paths']) if (!androidManifest.includes(marker)) throw new Error('Android manifest missing: ' + marker);
if (/android\.permission\.INTERNET/.test(androidManifest)) throw new Error('The Android app must not request internet access for child data or offline speech.');
if (activity.includes('ACTION_INSTALL_TTS_DATA') || activity.includes('requestInstallTtsData')) throw new Error('Bundled speech must not require external TTS data installation.');
if (activity.includes('AvaCore')) throw new Error('Obsolete AvaCore dependency wording remains in the Android bridge.');
if (activity.includes('englishToSpeech') || activity.includes('englishTtsReady')) throw new Error('The activity must use one bilingual TTS instance.');
if (activity.includes('new TextToSpeech(this') || !activity.includes('ensureTtsInitialized()')) throw new Error('TTS must be initialized lazily after an explicit speech request, not during cold start.');
for (const marker of ['AndroidBridge', 'createPrintDocumentAdapter', 'onShowFileChooser', 'shareJson']) if (!activity.includes(marker)) throw new Error('Android activity missing: ' + marker);
if (!activity.includes('params.getAcceptTypes()') || activity.includes('picker.setType("application/json")')) throw new Error('Android file picker must honor WebView image/document MIME types, not force JSON.');
if (!activity.includes('FLAG_GRANT_PERSISTABLE_URI_PERMISSION') || !activity.includes('takePersistableUriPermission') || !activity.includes('EXTRA_LOCAL_ONLY')) throw new Error('Android image picker must retain read access to selected local image/document URIs.');
if (!activity.includes('UtteranceProgressListener') || !activity.includes('reportSpeechState("started")') || !activity.includes('reportSpeechState("synthesis_error")')) throw new Error('Native speech must report actual playback start and synthesis failures.');
if (!html.includes('extensionLooksImage') || !html.includes('declaredImage')) throw new Error('Family photo import must tolerate Android providers that omit image MIME metadata.');

for (const marker of ['function renderFamilyPhotoEffect(source,style){return Promise.resolve(source);}', 'familyPhotoSource(id)', 'family-filter-cartoon', 'family-filter-watercolor', 'littleWorldPhotoStyle_v1']) {
  if (!html.includes(marker)) throw new Error('Restored non-destructive family photo display filters missing: ' + marker);
}
if (!/applyFamilyPhotoStyle\(style\)/.test(html)) throw new Error('Family photo style selection is not connected to the renderer.');

if (!html.includes("arr=arr.filter((item,index)=>index%5===age)")) throw new Error('Stories must be separated into distinct age-band pools.');
if (!html.includes('window.alphabetIndex') || !html.includes('حرف بعدی →') || !html.includes("item[2].slice(0,visibleExamples)")) throw new Error('Alphabet lesson must show one letter at a time with age-adjusted examples.');
if (!speechService.includes('request.text.orEmpty()') || !speechService.includes('API 24+') || !speechService.includes('callback.start(TinyAvaEngine.SAMPLE_RATE, AudioFormat.ENCODING_PCM_16BIT, 1) != TextToSpeech.SUCCESS') || !speechService.includes('SynthesisCallback.audioAvailable rejected PCM chunk') || !speechService.includes('SynthesisCallback rejected the age-adjusted pause')) throw new Error('TTS service must remain API 23 compatible and report audio callback failures.');
if (!speechService.includes('request.text.orEmpty()') || speechService.includes('request.charSequenceText') || !speechService.includes('if (!stopped.get() && !emittedAudio)') || !speechService.includes('val chunkLimit = (maxChunk.coerceAtLeast(2) and -2)')) throw new Error('Offline speech must use the API-23-safe text getter, reject silent synthesis, and stream aligned PCM chunks.');
if (!speechService.includes('Do not load the three ONNX sessions') || !speechService.includes('Log.e("TinyAvaTtsService", "Offline synthesis failed')) throw new Error('Offline speech must lazy-load models and report synthesis failures.');
for (const hook of ['onLoadLanguage', 'onLoadVoice']) {
  const match = speechService.match(new RegExp('override fun ' + hook + '[\\s\\S]*?\\n    }'));
  if (!match || match[0].includes('ensureLoaded') || match[0].includes('Thread {')) {
    throw new Error('TinyAva must not initialize ONNX sessions during ' + hook + '; load only on first synthesis.');
  }
}
const appGradle = fs.readFileSync(path.join(root, 'app/build.gradle'), 'utf8');
for (const marker of ['downloadTinyAvaAssets', 'tiny-ava-v2.onnx', 'g2p_encoder.onnx', 'g2p_decoder.onnx', 'lexicon_en.tsv', 'onnxruntime-android']) {
  if (!appGradle.includes(marker)) throw new Error('Offline speech build configuration missing: ' + marker);
}
for (const marker of ['.tts.TinyAvaApp', '.tts.TinyAvaTtsService', 'android.permission.BIND_TEXT_SERVICE']) {
  if (!androidManifest.includes(marker)) throw new Error('Offline TTS manifest registration missing: ' + marker);
}

const speechApp = fs.readFileSync(path.join(root, 'app/src/main/java/com/donyayekoochoolooha/tts/TinyAvaApp.kt'), 'utf8');
const speechNormalizer = fs.readFileSync(path.join(root, 'app/src/main/java/com/donyayekoochoolooha/tts/engine/PersianTextNormalizer.kt'), 'utf8');
for (const marker of ['TextToSpeechService', 'parisaVoice', 'manaVoice', 'mayaVoice', 'synthesizeSentence',
  'ageBandPauseMs', 'agePitchRange', 'streamAgeAdjustedPause']) {
  if (!speechService.includes(marker)) throw new Error('Offline bilingual voice service missing: ' + marker);
}
for (const marker of ['speechAgeBand', 'setSpeechAgeBand']) {
  if (!speechApp.includes(marker)) throw new Error('Age-aware speech application state missing: ' + marker);
}
if (!speechNormalizer.includes('(?<=[.!؟?…؛;][')) throw new Error('Semicolon line breaks are not converted into age-adjusted speech pauses.');
if (!html.includes('setSpeechAgeBand(age)')) throw new Error('The active child age band is not sent to native speech.');
for (const marker of ['setPersianVoice', 'setSpeechRate', 'setSpeechAgeBand', 'getPackageName()', 'getSpeechStatus']) {
  if (!activity.includes(marker)) throw new Error('MainActivity offline speech bridge missing: ' + marker);
}
for (const marker of ['persianVoice', 'previewVoice', 'شنیدن نمونه فارسی', 'شنیدن نمونه انگلیسی']) {
  if (!html.includes(marker)) throw new Error('Voice settings UI missing: ' + marker);
}
const elementMap = new Map();
function element(id) {
  if (!elementMap.has(id)) elementMap.set(id, {
    id, value: id === 'age' || id === 'growthDomain' ? '0' : id === 'growthLevel' ? '1' : '',
    selectedOptions: [{ text: '۱ تا ۲ سال' }], innerHTML: '', textContent: '', hidden: false,
    className: '', style: {}, files: [],
    classList: { add() {}, remove() {}, contains() { return false; } }, dataset: {}, children: [],
    addEventListener() {}, removeEventListener() {}, appendChild(child) { this.children.push(child); }, remove() {}, click() {},
    setAttribute() {}, removeAttribute() {}, getAttribute() { return null; }
  });
  return elementMap.get(id);
}
const storageData = new Map();
const localStorage = {
  getItem(key) { return storageData.has(key) ? storageData.get(key) : null; },
  setItem(key, value) { storageData.set(key, String(value)); },
  removeItem(key) { storageData.delete(key); },
  key(index) { return [...storageData.keys()][index] ?? null; },
  get length() { return storageData.size; }
};
const sandbox = {
  document: { getElementById: element, createElement: tag => element('created-' + tag), body: element('body') },
  localStorage, navigator: {}, location: { protocol: 'file:' }, alert() {}, confirm() { return false; },
  setTimeout() {}, Blob: class Blob {}, URL: { createObjectURL() { return 'blob:mock'; }, revokeObjectURL() {} },
  FileReader: class FileReader {}, addEventListener() {}, print() {}, console
};
sandbox.window = sandbox;
vm.createContext(sandbox);
vm.runInContext(inlineScripts.join('\n'), sandbox, { timeout: 5000 });
const jalaliDateRoundTrip = vm.runInContext("jalaliToGregorian('۱۴۰۵/۰۹/۱۳', true)", sandbox);
const jalaliMonthRoundTrip = vm.runInContext("jalaliToGregorian('۱۴۰۵/۰۹', false)", sandbox);
const jalaliFormatted = vm.runInContext("jalaliInput('2026-12-04', true)", sandbox);
if (jalaliDateRoundTrip !== '2026-12-04' || jalaliMonthRoundTrip !== '2026-12' || jalaliFormatted !== '۱۴۰۵/۰۹/۱۳') {
  throw new Error('Persian calendar conversion failed: ' + JSON.stringify({jalaliDateRoundTrip, jalaliMonthRoundTrip, jalaliFormatted}));
}
for (const marker of ['growthDateFa','growthPeriodFa','periodAFa','periodBFa','quarterEndFa']) {
  if (!html.includes(marker)) throw new Error('Persian growth date input missing: ' + marker);
}
element('growthDateFa').value = '۱۴۰۵/۰۹/۱۳';
vm.runInContext("syncJalaliInput('growthDateFa','growthDate',true)", sandbox);
if (element('growthDate').value !== '2026-12-04' || element('growthPeriod').value !== '2026-12' || element('growthPeriodFa').value !== '۱۴۰۵/۰۹') {
  throw new Error('Persian date selection did not synchronize the saved observation period.');
}
element('growthPeriodFa').value = '۱۴۰۵/۰۸';
vm.runInContext("syncJalaliInput('growthPeriodFa','growthPeriod',false)", sandbox);
if (element('growthPeriod').value !== '2026-11' || !/^2026-11-/.test(element('growthDate').value) || element('growthDateFa').value !== '۱۴۰۵/۰۸/۱۵') {
  throw new Error('Persian month selection did not synchronize its representative observation date.');
}
vm.runInContext("show('alphabet')", sandbox, { timeout: 3000 });
let alphabetMarkup = element('panel').innerHTML;
if ((alphabetMarkup.match(/class="card alphabet-card"/g) || []).length !== 1) throw new Error('Persian alphabet must show exactly one teaching card at a time.');
if (!alphabetMarkup.includes('آب') || !alphabetMarkup.includes('💧') || !alphabetMarkup.includes('شنیدن صدای حرف') || !alphabetMarkup.includes('حرف بعدی')) throw new Error('Persian alphabet examples, pronunciation, or next-letter navigation are missing.');
if ((alphabetMarkup.match(/class="alphabet-example"/g) || []).length !== 1) throw new Error('The youngest age band must show one Persian picture example for the current letter.');
vm.runInContext('window.alphabetIndex=1; window.drawAlphabet()', sandbox, { timeout: 2000 });
if ((element('panel').innerHTML.match(/class="card alphabet-card"/g) || []).length !== 1 || !element('panel').innerHTML.includes('2 از 33')) throw new Error('Persian next-letter navigation does not advance exactly one letter.');
for (let age = 0; age < 5; age++) {
  vm.runInContext('age = ' + age + '; window.alphabetLang="fa"; window.alphabetIndex=0; window.drawAlphabet();', sandbox, { timeout: 2000 });
  const markup=element('panel').innerHTML;
  if (!markup.includes(['۱ تا ۲ سال','۲ تا ۳ سال','۳ تا ۴ سال','۴ تا ۵ سال','۵ تا ۶ سال'][age])) throw new Error('Persian alphabet module does not adapt to age band ' + age);
  if ((markup.match(/class="alphabet-example"/g) || []).length !== [1,2,3,3,3][age]) throw new Error('Persian alphabet example count does not adapt to age band ' + age);
}
vm.runInContext("age=0; window.alphabetLang='en'; window.alphabetIndex=0; window.drawAlphabet()", sandbox, { timeout: 3000 });
alphabetMarkup = element('panel').innerHTML;
if ((alphabetMarkup.match(/class="card alphabet-card"/g) || []).length !== 1) throw new Error('English alphabet must show exactly one letter at a time.');
if (!alphabetMarkup.includes('Apple') || !alphabetMarkup.includes('شنیدن مثال') || !alphabetMarkup.includes('حرف بعدی')) throw new Error('English alphabet examples, pronunciation, or next-letter navigation are missing.');
if ((alphabetMarkup.match(/class="alphabet-example"/g) || []).length !== 1) throw new Error('The youngest age band must show one English picture example for the current letter.');
for (let age = 0; age < 5; age++) {
  vm.runInContext('age = ' + age + '; window.alphabetLang="en"; window.alphabetIndex=0; window.drawAlphabet();', sandbox, { timeout: 2000 });
  if (!element('panel').innerHTML.includes(['۱ تا ۲ سال','۲ تا ۳ سال','۳ تا ۴ سال','۴ تا ۵ سال','۵ تا ۶ سال'][age])) throw new Error('English alphabet module does not adapt to age band ' + age);
}
vm.runInContext("age=0; indices.math=0; show('math')", sandbox, { timeout: 3000 });
let numberMarkup = element('panel').innerHTML;
if (!numberMarkup.includes('number-hero') || !numberMarkup.includes('هیچ سیبی') || !numberMarkup.includes('شنیدن عدد فارسی')) throw new Error('Visual number module is missing the zero/counting lesson or speech controls.');
vm.runInContext("age=4; indices.math=10; show('math')", sandbox, { timeout: 3000 });
numberMarkup = element('panel').innerHTML;
if (!numberMarkup.includes('ده') || !numberMarkup.includes('❤️ ❤️ ❤️ ❤️ ❤️ ❤️ ❤️ ❤️ ❤️ ❤️') || !numberMarkup.includes('۵ تا ۶ سال')) throw new Error('Visual number module must reach ten and adapt for the oldest age band.');

// Exercise three independent family profiles and their child-scoped growth keys.
for (const [name, band] of [['آرین',0],['رها',2],['نیما',4]]) {
  if (vm.runInContext('familyProfiles.length', sandbox) > 0) vm.runInContext('prepareNewChild()', sandbox, { timeout: 2000 });
  element('nm').value = name; element('eng').value = name; element('age').value = String(band);
  vm.runInContext('saveProfile()', sandbox, { timeout: 2000 });
}
const familyCount = vm.runInContext('familyProfiles.length', sandbox);
if (familyCount !== 3) throw new Error('Family profile test expected three children; found ' + familyCount);
const familyIds = vm.runInContext('familyProfiles.map(p => p.id)', sandbox);
vm.runInContext('switchChildProfile(' + JSON.stringify(familyIds[0]) + ')', sandbox, { timeout: 2000 });
if (vm.runInContext('age', sandbox) !== 0) throw new Error('First child age band did not restore.');
vm.runInContext('switchChildProfile(' + JSON.stringify(familyIds[2]) + ')', sandbox, { timeout: 2000 });
if (vm.runInContext('age', sandbox) !== 4) throw new Error('Third child age band did not restore.');
if (!storageData.has('littleWorldFamilyProfiles_v1') || !storageData.has('littleWorldActiveChild_v1')) throw new Error('Family profiles were not persisted locally.');
// Simulate an app process restart: discard in-memory state, then restore profiles and photos from local storage.
vm.runInContext(`(() => {
  const active = activeProfile();
  if (!active) throw new Error('No active profile before restart.');
  active.photo = 'data:image/jpeg;base64,TEST_CHILD_PHOTO';
  motherPhotoData = 'data:image/jpeg;base64,TEST_MOTHER_PHOTO';
  localStorage.setItem(MOTHER_STORE, motherPhotoData);
  familyWrite();
  familyProfiles = [];
  activeChildId = '';
  motherPhotoData = '';
  familyRead();
  return { profiles: familyProfiles.length, active: activeProfile()?.child, childPhoto: activeProfile()?.photo, motherPhoto: motherPhotoData };
})()`, sandbox, { timeout: 2000 });
const restoredFamilyState = vm.runInContext(`({
  count: familyProfiles.length,
  active: activeProfile()?.child,
  childPhoto: activeProfile()?.photo,
  motherPhoto: motherPhotoData,
  storedActiveId: localStorage.getItem(ACTIVE_STORE),
  activeId: activeChildId
})`, sandbox);
if (restoredFamilyState.count !== 3 || restoredFamilyState.active !== 'نیما' ||
    restoredFamilyState.childPhoto !== 'data:image/jpeg;base64,TEST_CHILD_PHOTO' ||
    restoredFamilyState.motherPhoto !== 'data:image/jpeg;base64,TEST_MOTHER_PHOTO') {
  throw new Error('Family restart restore mismatch: ' + JSON.stringify(restoredFamilyState));
}
vm.runInContext(`window.setFamilyPhotoStyle('watercolor'); familyProfiles = []; activeChildId = ''; motherPhotoData = ''; familyRead(); renderFamilyHome();`, sandbox, { timeout: 2000 });
if (storageData.get('littleWorldPhotoStyle_v1') !== 'watercolor' ||
    vm.runInContext("$('familyPhotoStyle').value", sandbox) !== 'watercolor') {
  throw new Error('Family photo display style did not persist across reload.');
}
const inventory = vm.runInContext(`Object.fromEntries(Object.entries(expanded).map(([key, items]) => [key, items.length]))`, sandbox);
const requiredLearningModules = ['science','math','language','movement','social','safety','art','hygiene','independence'];
const moduleUniqueness = vm.runInContext(`Object.fromEntries(Object.entries(expanded).map(([key, items]) => [key, new Set(items.map(item => String(item[1] || '').trim().toLocaleLowerCase())).size]))`, sandbox);
const moduleContentUniqueness = vm.runInContext(`Object.fromEntries(Object.entries(expanded).map(([key, items]) => [key, new Set(items.map(item => Array.isArray(item) ? item.slice(4, 8).map(value => String(value || '').trim()).join('|').toLocaleLowerCase() : JSON.stringify(item))).size]))`, sandbox);
const shortModules = requiredLearningModules.filter(key =>
  (inventory[key] || 0) < 40 ||
  (moduleUniqueness[key] || 0) < 40 ||
  (moduleContentUniqueness[key] || 0) < 40
);
if (shortModules.length) {
  const report = shortModules.map(key => key + ': ' + (inventory[key] || 0) + '/40 total, ' +
    (moduleUniqueness[key] || 0) + '/40 unique titles, ' +
    (moduleContentUniqueness[key] || 0) + '/40 unique content/activity records').join(', ');
  throw new Error('Learning content release gate: every module needs at least 40 distinct items with non-duplicated learning content and activities. Current counts: ' + report);
}
// Exercise the interactive circular life-cycle module, its stage rotation, and all seven cycle choices.
vm.runInContext("age=0; growIndex=3; show('grow')", sandbox, { timeout: 3000 });
let cycleMarkup = element('panel').innerHTML;
if (!cycleMarkup.includes('life-cycle-wheel') || !cycleMarkup.includes('مرحله 1 از 5') || !cycleMarkup.includes('🌱') ||
    !cycleMarkup.includes('مرحله بعدی') || !cycleMarkup.includes('life-cycle-orbit')) {
  throw new Error('Life-cycle module must open at stage one in a circular interactive layout.');
}
vm.runInContext('window.moveLifeCycleStage(1)', sandbox, { timeout: 2000 });
cycleMarkup = element('panel').innerHTML;
if (!cycleMarkup.includes('مرحله 2 از 5') || !cycleMarkup.includes('جوانه')) throw new Error('Life-cycle next-stage control did not advance and rotate the cycle.');
vm.runInContext('window.moveLifeCycleStage(-1)', sandbox, { timeout: 2000 });
if (!element('panel').innerHTML.includes('مرحله 1 از 5')) throw new Error('Life-cycle previous-stage control did not return to the first stage.');
const lifeCycleChecks = vm.runInContext(`Object.fromEntries(['plant','butterfly','frog','chicken','sunflowers','cherry','ladybug'].map(key => {
  window.changeLifeCycle(key);
  return [key, { count: lifeCycles[key].items.length, rendered: $('panel').innerHTML.includes(lifeCycles[key].title), startsAtOne: $('panel').innerHTML.includes('مرحله 1 از ' + lifeCycles[key].items.length) }];
}))`, sandbox, { timeout: 3000 });
for (const [key, result] of Object.entries(lifeCycleChecks)) {
  if (!result.rendered || !result.startsAtOne || result.count < 4) throw new Error('Life-cycle option failed to render from its first stage: ' + key);
}
vm.runInContext("window.changeLifeCycle('ladybug'); window.setLifeCycleStage(4); window.moveLifeCycleStage(1)", sandbox, { timeout: 2000 });
if (!element('panel').innerHTML.includes('مرحله 1 از 5')) throw new Error('Life-cycle next-stage control must wrap from the final stage to the first.');
vm.runInContext("age=4; window.changeLifeCycle('cherry')", sandbox, { timeout: 2000 });
if (!element('panel').innerHTML.includes('پیش‌بینی کند')) throw new Error('Life-cycle learning guidance does not adapt to the oldest age band.');
// Exercise the illustrated growth wheel with saved and missing observations.
vm.runInContext("show('growth')", sandbox, { timeout: 3000 });
const emptyGrowthMarkup = element('panel').innerHTML;
for (const marker of ['growthChartPeriod', 'growthRadialChart', 'growthArrow', 'بدون مشاهده']) {
  if (!emptyGrowthMarkup.includes(marker)) throw new Error('Growth wheel missing required UI marker: ' + marker);
}
const growthChild = vm.runInContext('activeChildId', sandbox);
sandbox.localStorage.setItem('littleWorldGrowth_' + growthChild, JSON.stringify([
  { period: '2026-11', domain: 0, level: 3, date: '2026-11-05', indicator: 'sample', note: 'sample observation' },
  { period: '2026-12', domain: 0, level: 4, date: '2026-12-05', indicator: 'sample', note: 'sample observation' }
]));
vm.runInContext("show('growth')", sandbox, { timeout: 3000 });
const savedGrowthMarkup = element('panel').innerHTML;
if (!savedGrowthMarkup.includes('4.0 از ۴') || !savedGrowthMarkup.includes('بدون مشاهده')) {
  throw new Error('Growth wheel must display saved averages while keeping unobserved domains missing.');
}
if (typeof sandbox.updateGrowthChart !== 'function') throw new Error('Growth chart period selector callback is missing.');
// Exercise the new independent-life-skills module for every age band before unrelated content gates.
for (let age = 0; age < 5; age++) {
  vm.runInContext('age = ' + age + '; $("age").selectedOptions = [{text: ageNames[' + age + ']}]; show("independence");', sandbox, { timeout: 2000 });
  const panel = element('panel').innerHTML;
  if (!panel.includes('سطح استقلال متناسب با سن:') || !/از \d+ مورد/.test(panel)) {
    throw new Error('Independent life-skills module did not render correctly for age band ' + age);
  }
}
const contentArrays = vm.runInContext(`({
  stories: expanded.stories.length,
  uniqueStories: new Set(expanded.stories.map(item => JSON.stringify(item))).size,
  uniqueStoryBodies: new Set(expanded.stories.map(item => String(item[4] || '').replace(/[\\s،؛,.!?]/g, '').toLocaleLowerCase() + '|' + String(item[5] || '').replace(/[\\s,.;!?]/g, '').toLocaleLowerCase())).size,
  sourceSongs: songsByAge.reduce((sum, group) => sum + group.length, 0),
  renderedSongs: (expanded.songs || []).length,
  uniqueSongTitles: new Set((expanded.songs || []).map(item => String(item[1] || '').trim().toLocaleLowerCase())).size,
  uniqueSongBodies: new Set((expanded.songs || []).map(item => String(item[4] || '').replace(/[\\s،؛,.!?]/g, '').toLocaleLowerCase())).size,
  ageBandSongCounts: songsByAge.map(group => group.length)
})`, sandbox);
if (contentArrays.stories < 40 || contentArrays.uniqueStories < 40 || contentArrays.uniqueStoryBodies < 40) throw new Error('Story release gate: at least 40 distinct stories with unique bilingual narratives required; found ' + contentArrays.stories + ' total / ' + contentArrays.uniqueStories + ' unique records / ' + contentArrays.uniqueStoryBodies + ' unique bilingual narratives.');
const storyStructure = vm.runInContext(`expanded.stories.every(item => Array.isArray(item) && item.length >= 8 &&
  String(item[1] || '').trim() && String(item[4] || '').trim() && String(item[5] || '').trim() &&
  String(item[6] || '').trim() && String(item[7] || '').trim())`, sandbox);
if (!storyStructure) throw new Error('Every story must include a title, Persian and English narrative, practical activity, and worksheet idea.');
const storyAgePools = vm.runInContext(`Array.from({length:5}, (_,age) => expanded.stories.filter((item,index) => index % 5 === age))`, sandbox);
if (storyAgePools.some(pool => pool.length < 8)) throw new Error('Every age band must have at least eight stories in its own pool.');
const ageStoryTitles = storyAgePools.flat().map(item => String(item[1] || '').trim().toLocaleLowerCase());
if (new Set(ageStoryTitles).size !== ageStoryTitles.length) throw new Error('A story title is shared between age bands; story pools must not overlap.');
for (let age = 0; age < 5; age++) {
  vm.runInContext('age = ' + age + '; indices.stories = 0; show("stories");', sandbox, { timeout: 2000 });
  const storyMarkup = element('panel').innerHTML;
  if (!storyMarkup.includes('داستان دوزبانه') || storyMarkup.length < 1200) throw new Error('Story narration is too short or did not render for age band ' + age + '.');
}
if (contentArrays.sourceSongs < 40 || contentArrays.renderedSongs < contentArrays.sourceSongs ||
    contentArrays.renderedSongs < 40 || contentArrays.uniqueSongTitles < 40 || contentArrays.uniqueSongBodies < 40) {
  throw new Error('Visible song/poem release gate: source and rendered banks each need 40 distinct entries; found source=' +
    contentArrays.sourceSongs + ', rendered=' + contentArrays.renderedSongs + ', unique titles=' +
    contentArrays.uniqueSongTitles + ', unique Persian bodies=' + contentArrays.uniqueSongBodies + '.');
}
if (contentArrays.ageBandSongCounts.length !== 5 || contentArrays.ageBandSongCounts.some(count => count < 8)) {
  throw new Error('Song/poem bank must provide at least 8 entries in each of the five age bands; found ' + contentArrays.ageBandSongCounts.join(', ') + '.');
}
const poemStructure = vm.runInContext(`songsByAge.flat().every(poem =>
  poem && typeof poem.title === 'string' && poem.title.trim() &&
  Array.isArray(poem.fa) && poem.fa.length >= 2 &&
  Array.isArray(poem.en) && poem.en.length >= 2 &&
  poem.fa.length === poem.en.length &&
  (!poem.pron || poem.pron.length === 0 ||
    (poem.pron.length === poem.en.length && poem.pron.every(line => /[\\u0600-\\u06FF]/.test(line))))
)`, sandbox);
if (!poemStructure) throw new Error('Every poem needs a title, at least two parallel Persian/English lines, and either valid Persian-script phonetics or no phonetics.');
const poemRenderSmoke = vm.runInContext(`(() => {
  age = 0;
  indices.songs = 0;
  show('songs');
  const first = $('panel').innerHTML;
  indices.songs = songsByAge[0].length - 1;
  show('songs');
  const last = $('panel').innerHTML;
  return { first, last, count: songsByAge[0].length };
})()`, sandbox, { timeout: 3000 });
const poemRenderChecks = {
  firstHasTitle: poemRenderSmoke.first.includes(String(vm.runInContext('expanded.songs[0][1]', sandbox))),
  firstHasSpeechControl: poemRenderSmoke.first.includes('onclick="speak('),
  hasPreviousControl: poemRenderSmoke.last.includes('مورد قبلی'),
  lastHasNext: poemRenderSmoke.last.includes('بعدی'),
  renderedCountMatchesAge: poemRenderSmoke.count === vm.runInContext('songsByAge[0].length', sandbox),
  count: poemRenderSmoke.count,
  sourceCount: contentArrays.sourceSongs
};
if (Object.values(poemRenderChecks).some(value => value === false)) {
  throw new Error('Visible poem carousel smoke test failed: ' + JSON.stringify(poemRenderChecks));
}
if (poemRenderSmoke.first.includes('تلفظ تقریبی: ') && !poemRenderSmoke.first.includes('لیتل')) {
  throw new Error('Poem UI is showing an unverified/empty phonetic guide.');
}
if (!/const baseRate=age===0\?\.78:age===1\?\.86:age===2\?\.92:age===3\?\.96:1/.test(html)) {
  throw new Error('Native speech is missing the five age-banded speech-rate settings.');
}
for (let age = 0; age < 5; age++) {
  vm.runInContext('age = ' + age + '; $("age").selectedOptions = [{text: ageNames[' + age + ']}];', sandbox);
  for (const tab of expectedTabs) {
    vm.runInContext('show(' + JSON.stringify(tab) + ');', sandbox, { timeout: 2000 });
    if (!element('panel').innerHTML) throw new Error('Empty panel for tab ' + tab + ' at age band ' + age);
  }
}
const learningVocabCounts = vm.runInContext('lessons.map(group => group.length)', sandbox);
if (learningVocabCounts.some(count => count < 40)) throw new Error('Vocabulary module release gate: every age band needs at least 40 items; found ' + learningVocabCounts.join(', ') + '.');
for (const tab of ['mission', 'feelings', 'teacher']) {
  vm.runInContext('show(' + JSON.stringify(tab) + ');', sandbox, { timeout: 2000 });
}
const teacherBaseMatch = html.match(/const teacherPlans\s*=\s*(\[[\s\S]*?\]);\s*const teacherExtra\s*=/);
const teacherExtraMatch = html.match(/const teacherExtra\s*=\s*(\[[\s\S]*?\])\s*;\s*teacherPlans\.forEach/);
if (!teacherBaseMatch || !teacherExtraMatch) throw new Error('Teacher plan content arrays are missing.');
const teacherBase = vm.runInNewContext('(' + teacherBaseMatch[1] + ')');
const teacherExtra = vm.runInNewContext('(' + teacherExtraMatch[1] + ')');
if (teacherBase.length !== 5 || teacherExtra.length !== 5) throw new Error('Teacher plans must cover all five age bands.');
const teacherPlanCounts = teacherBase.map((group, i) => group.length + teacherExtra[i].length);
if (teacherPlanCounts.some(count => count < 8)) throw new Error('Teacher plan module needs at least 8 plans per age band; found ' + teacherPlanCounts.join(', ') + '.');
const additionalCounts = vm.runInContext(`({
  hygiene: expanded.hygiene.length,
  opposites: oppositesBank.length,
  feelings: window._feelingsItemCount || 0,
  missions: window._missionCount || 0
})`, sandbox);
additionalCounts.teacherPlans = teacherPlanCounts.reduce((sum, count) => sum + count, 0);
const gameBankMatch = html.match(/const gameQuizBank\s*=\s*(\[[\s\S]*?\])\s*;\s*let gameQuizIndex/);
if (!gameBankMatch) throw new Error('Games module release gate: quiz challenge bank was not found.');
let gameQuizBank;
try { gameQuizBank = JSON.parse(gameBankMatch[1]); }
catch (error) { throw new Error('Games module quiz challenge bank is not valid JSON: ' + error.message); }
const gameChallengeCount = gameQuizBank.length;
const uniqueGameChallenges = new Set(gameQuizBank.map(item => String(item.q || '').trim().toLocaleLowerCase()));
if (gameChallengeCount < 40 || uniqueGameChallenges.size < 40) throw new Error('Games module release gate: at least 40 distinct quiz challenges required; found ' + gameChallengeCount + ' total / ' + uniqueGameChallenges.size + ' unique.');
const shortAdditional = Object.entries(additionalCounts).filter(([, count]) => count < 40);
if (shortAdditional.length) throw new Error('Core module 40-item release gate: ' + shortAdditional.map(([name, count]) => name + ': ' + count + '/40').join(', '));
// Release checks for bilingual audio on every module, persistent 40-step mission navigation, and 30 distinct mini-games.
for (const tab of expectedTabs) {
  vm.runInContext('show(' + JSON.stringify(tab) + ');', sandbox, { timeout: 2000 });
  const markup = element('panel').innerHTML;
  // Utility/reference modules intentionally omit module-level bilingual audio bars.
  if (['movement','growth','sources','privacy','print','teacher','art'].includes(tab)) continue;
  if (!markup.includes('شنیدن فارسی') || !markup.includes('English audio')) {
    throw new Error('Bilingual speech controls missing from module: ' + tab);
  }
}
vm.runInContext("window.missionIndex=0; show('mission')", sandbox, { timeout: 3000 });
const firstMission = element('panel').innerHTML;
const missionCount = vm.runInContext('window._missionCount', sandbox);
if (missionCount !== 40 || !firstMission.includes('1 از 40')) throw new Error('Mission module must expose all 40 missions and start at 1.');
vm.runInContext("window.missionIndex=1; show('mission')", sandbox, { timeout: 3000 });
const secondMission = element('panel').innerHTML;
if (!secondMission.includes('2 از 40') || firstMission === secondMission) throw new Error('Mission next-step state did not persist across render.');
vm.runInContext("window.missionIndex=39; show('mission')", sandbox, { timeout: 3000 });
if (!element('panel').innerHTML.includes('40 از 40')) throw new Error('Mission module cannot reach its 40th activity.');
vm.runInContext("window.missionIndex=40; show('mission')", sandbox, { timeout: 3000 });
if (!element('panel').innerHTML.includes('1 از 40')) throw new Error('Mission navigation does not wrap at the end.');
const miniGameCount = vm.runInContext('miniGames.length', sandbox);
if (miniGameCount < 30) throw new Error('Mini-games module must provide at least 30 activities; found ' + miniGameCount);
const shuffledPositions = vm.runInContext(`(()=>{const positions=[];for(let i=0;i<12;i++){const q=randomizeAnswerOptions({opts:['A','B','C'],a:0},'a');if(q.opts[q.a]!=='A')throw new Error('Correct answer mapping was lost during shuffle');positions.push(q.a);}return positions;})()`, sandbox);
if (new Set(shuffledPositions).size < 2 || shuffledPositions.some((position,index)=>index>0&&position===shuffledPositions[index-1])) throw new Error('Correct answers must move between option positions and not remain fixed.');
if (!html.includes('songReadingReferences') || !html.includes('readingReference') || !html.includes('منبع و اعتبار محتوا') || !html.includes('https://www.kanoonarchive.org/works')) throw new Error('Age-banded poetry source references are missing.');
vm.runInContext("show('games')", sandbox, { timeout: 3000 });
if (!element('panel').innerHTML.includes('بازی 1 از 30') || !element('panel').innerHTML.includes('English audio')) throw new Error('Mini-games initial screen or bilingual audio missing.');
vm.runInContext('window.nextMiniGame()', sandbox, { timeout: 3000 });
if (!element('panel').innerHTML.includes('بازی 2 از 30')) throw new Error('Mini-game next button does not advance.');
// Compact module layout and one module-level bilingual audio bar; item-specific pronunciation controls remain intact.
if (!html.includes('#panel.module-modal .activity{padding:8px 10px') || !html.includes('max-height:calc(100dvh - 16px)')) throw new Error('Compact single-screen module layout styles are missing.');
for (const tab of expectedTabs) {
  vm.runInContext('show(' + JSON.stringify(tab) + ');', sandbox, { timeout: 2000 });
  const markup = element('panel').innerHTML;
  const audioBarCount = (markup.match(/class="actions noPrint module-audio-controls"/g) || []).length;
  const silent=['movement','growth','sources','privacy','print','hygienePrint','teacher','art'].includes(tab);
  if (silent && audioBarCount !== 0) throw new Error('Unneeded audio in '+tab);
  if (!silent && audioBarCount > 1) throw new Error('Duplicate audio in '+tab);
  if (['learn','games','songs'].includes(tab) && audioBarCount !== 1) throw new Error('Educational audio missing in '+tab);
}
vm.runInContext("show('games'); window.answerMiniGame(activeMiniGame.a); window.answerMiniGame(activeMiniGame.a);",sandbox,{timeout:3000});
if(vm.runInContext("readLearningActivity().filter(x=>x.correct).length",sandbox)!==1)throw new Error('Game result must persist exactly once per displayed question');
vm.runInContext("show('growth')",sandbox,{timeout:3000});
if(!element('panel').innerHTML.includes('1 پاسخ درست از 1'))throw new Error('Game results missing from growth report');
if (!html.includes('function paginateModuleContent(panel,tab)') || !html.includes('data-page-prev') || !html.includes('data-page-next') || !html.includes('صفحه بعد')) throw new Error('Long modules must use single-screen pagination with previous/next controls.');
if (!html.includes('songReadingReferences') || !html.includes('contentCredit') || !html.includes('readingRef.detail')) throw new Error('Poetry cards must show clear authorship and age-matched reading references.');
if (!html.includes('retryOfflineSpeech()') || !html.includes('درخواست راه‌اندازی دوباره موتور صوتی ثبت شد') || !html.includes('پخش واقعی صدا آغاز شد')) throw new Error('Speech UI must distinguish queued speech from actual playback.');
const nativeActivity = fs.readFileSync(path.join(root, 'app/src/main/java/com/donyayekoochoolooha/MainActivity.java'), 'utf8');
for (const voice of ['fa-IR-mana-local','fa-IR-parisa-local','en-US-maya-local','engine.setVoice(selectedVoice)','retrySpeechEngine()','new Voice(voiceName']) if (!nativeActivity.includes(voice)) throw new Error('Native speech must explicitly select bundled female voice: ' + voice);

if (!html.includes('Home dashboard: all learning modules are visible together') ||
    !html.includes('function moveProfileToSettings()') ||
    !html.includes('تنظیمات و پروفایل') ||
    !html.includes('returnHome();')) {
  throw new Error('Home dashboard/profile separation implementation is missing.');
}
for (const marker of ['function fitModuleViewport(tab)', "p.dataset.pageWidth='viewport';p.dataset.pageHeight='viewport'", "p.style.width='100vw';p.style.height='100vh';p.style.height='100dvh'", 'function refitCurrentModule()', 'visualViewport?.addEventListener']) {
  if (!html.includes(marker)) throw new Error('Full-device module viewport layout missing: ' + marker);
}
console.log('Validation passed: ' + expectedTabs.length + ' tabs x 5 age bands; HTML/JS, PWA assets, and Android bridges checked.');
