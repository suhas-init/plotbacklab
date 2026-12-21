// Inline companion entry point. Traces come directly from DuoTraceTest via run.js --record.
function mountDuo(container, hindi) {
  const traces = /*traces*/{
    "interrupted": [
      [0,"C HELLO",1,0,"HANDSHAKE","NONE","HANDSHAKE","IDLE",false,false,0],
      [0,"S HELLO_ACK",1,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"S STATE",2,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"C START",2,1,"UP","STARTING","UP","ARMED",true,false,0],
      [0,"S START_ACK",3,1,"UP","ARMED","UP","ARMED",true,false,0],
      [0,"S STATE",4,1,"UP","READY","UP","READY",true,false,0],
      [0,"C GO",3,1,"UP","GOING","UP","READY",true,false,0],
      [0,"S GO_ACK",5,1,"UP","TIMING","UP","READY",true,false,0],
      [0,"S STATE",6,1,"UP","TIMING","UP","TIMING",true,false,0],
      [0,"DOWN",0,1,"DOWN","INTERRUPTED","DOWN","IDLE",true,false,0],
      [0,"C HELLO",1,1,"HANDSHAKE","INTERRUPTED","UP","IDLE",true,false,0],
      [0,"S HELLO_ACK",1,1,"UP","INTERRUPTED","UP","IDLE",true,false,0],
      [0,"S STATE",2,1,"UP","INTERRUPTED","UP","IDLE",true,false,0],
      [0,"C START",2,2,"UP","STARTING","UP","ARMED",true,false,0],
      [0,"S START_ACK",3,2,"UP","ARMED","UP","ARMED",true,false,0],
      [0,"S STATE",4,2,"UP","READY","UP","READY",true,false,0],
      [0,"C GO",3,2,"UP","GOING","UP","READY",true,false,0],
      [0,"S GO_ACK",5,2,"UP","TIMING","UP","READY",true,false,0],
      [0,"S STATE",6,2,"UP","TIMING","UP","TIMING",true,false,0],
      [19100,"S RESULT",7,2,"UP","DONE","UP","IDLE",true,true,2],
      [19100,"C RESULT_ACK",4,2,"UP","DONE","UP","IDLE",true,false,2]
    ],
    "lostAck": [
      [0,"C HELLO",1,0,"HANDSHAKE","NONE","HANDSHAKE","IDLE",false,false,0],
      [0,"S HELLO_ACK",1,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"S STATE",2,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"C START",2,1,"UP","STARTING","UP","ARMED",true,false,0],
      [0,"S START_ACK",3,1,"UP","ARMED","UP","ARMED",true,false,0],
      [0,"S STATE",4,1,"UP","READY","UP","READY",true,false,0],
      [0,"C GO",3,1,"UP","GOING","UP","READY",true,false,0],
      [0,"S GO_ACK",5,1,"UP","TIMING","UP","READY",true,false,0],
      [0,"S STATE",6,1,"UP","TIMING","UP","TIMING",true,false,0],
      [19100,"S RESULT",7,1,"UP","DONE","UP","IDLE",true,true,1],
      [19100,"DROP RESULT_ACK",4,1,"UP","DONE","UP","IDLE",true,true,1],
      [21100,"S RESULT",8,1,"UP","DONE","UP","IDLE",true,true,1],
      [21100,"C RESULT_ACK",5,1,"UP","DONE","UP","IDLE",true,false,1],
      [21100,"S STATE",9,1,"UP","DONE","UP","IDLE",true,false,1]
    ],
    "lostResult": [
      [0,"C HELLO",1,0,"HANDSHAKE","NONE","HANDSHAKE","IDLE",false,false,0],
      [0,"S HELLO_ACK",1,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"S STATE",2,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"C START",2,1,"UP","STARTING","UP","ARMED",true,false,0],
      [0,"S START_ACK",3,1,"UP","ARMED","UP","ARMED",true,false,0],
      [0,"S STATE",4,1,"UP","READY","UP","READY",true,false,0],
      [0,"C GO",3,1,"UP","GOING","UP","READY",true,false,0],
      [0,"S GO_ACK",5,1,"UP","TIMING","UP","READY",true,false,0],
      [0,"S STATE",6,1,"UP","TIMING","UP","TIMING",true,false,0],
      [19100,"DROP RESULT",7,1,"UP","TIMING","UP","IDLE",true,true,0],
      [21100,"S RESULT",8,1,"UP","DONE","UP","IDLE",true,true,1],
      [21100,"C RESULT_ACK",4,1,"UP","DONE","UP","IDLE",true,false,1],
      [21100,"S STATE",9,1,"UP","DONE","UP","IDLE",true,false,1]
    ],
    "normal": [
      [0,"C HELLO",1,0,"HANDSHAKE","NONE","HANDSHAKE","IDLE",false,false,0],
      [0,"S HELLO_ACK",1,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"S STATE",2,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"C START",2,1,"UP","STARTING","UP","ARMED",true,false,0],
      [0,"S START_ACK",3,1,"UP","ARMED","UP","ARMED",true,false,0],
      [0,"S STATE",4,1,"UP","READY","UP","READY",true,false,0],
      [0,"C GO",3,1,"UP","GOING","UP","READY",true,false,0],
      [0,"S GO_ACK",5,1,"UP","TIMING","UP","READY",true,false,0],
      [0,"S STATE",6,1,"UP","TIMING","UP","TIMING",true,false,0],
      [19100,"S RESULT",7,1,"UP","DONE","UP","IDLE",true,true,1],
      [19100,"C RESULT_ACK",4,1,"UP","DONE","UP","IDLE",true,false,1]
    ],
    "stale": [
      [0,"C HELLO",1,0,"HANDSHAKE","NONE","HANDSHAKE","IDLE",false,false,0],
      [0,"S HELLO_ACK",1,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"S STATE",2,0,"UP","NONE","UP","IDLE",true,false,0],
      [0,"C START",2,1,"UP","STARTING","UP","ARMED",true,false,0],
      [0,"S START_ACK",3,1,"UP","ARMED","UP","ARMED",true,false,0],
      [0,"S STATE",4,1,"UP","READY","UP","READY",true,false,0],
      [0,"C GO",3,1,"UP","GOING","UP","READY",true,false,0],
      [0,"S GO_ACK",5,1,"UP","TIMING","UP","READY",true,false,0],
      [0,"S STATE",6,1,"UP","TIMING","UP","TIMING",true,false,0],
      [19100,"DROP RESULT",7,1,"UP","TIMING","UP","IDLE",true,true,0],
      [19100,"DOWN",0,1,"DOWN","INTERRUPTED","DOWN","IDLE",true,true,0],
      [19100,"C HELLO",1,1,"HANDSHAKE","INTERRUPTED","UP","IDLE",true,true,0],
      [19100,"S HELLO_ACK",1,1,"UP","INTERRUPTED","UP","IDLE",true,true,0],
      [19100,"S STATE",2,1,"UP","INTERRUPTED","UP","IDLE",true,true,0],
      [19100,"S RESULT",3,1,"UP","INTERRUPTED","UP","IDLE",true,true,0],
      [19100,"C RESULT_ACK",2,1,"UP","INTERRUPTED","UP","IDLE",true,false,0],
      [19100,"C START",3,2,"UP","STARTING","UP","ARMED",true,false,0],
      [19100,"S START_ACK",4,2,"UP","ARMED","UP","ARMED",true,false,0],
      [19100,"S STATE",5,2,"UP","READY","UP","READY",true,false,0],
      [19100,"C GO",4,2,"UP","GOING","UP","READY",true,false,0],
      [19100,"S GO_ACK",6,2,"UP","TIMING","UP","READY",true,false,0],
      [19100,"S STATE",7,2,"UP","TIMING","UP","TIMING",true,false,0],
      [38200,"S RESULT",8,2,"UP","DONE","UP","IDLE",true,true,2],
      [38200,"C RESULT_ACK",5,2,"UP","DONE","UP","IDLE",true,false,2]
    ]
  }/*end*/;
  const t = (en, hi) => hindi ? hi : en;
  const scenarios = {
    normal: [t('Normal transfer', 'सामान्य संचार'),
      t('The controller stores one timing. Its acknowledgement clears the station queue.',
        'नियंत्रक एक समय दर्ज करता है। पावती मिलने पर स्टेशन की कतार साफ़ हो जाती है।')],
    lostResult: [t('Drop the result', 'परिणाम रोकें'),
      t('No timing arrives. After two seconds on the test clock the station sends the result again.',
        'समय नहीं मिला। परीक्षण घड़ी पर दो सेकंड बाद स्टेशन फिर से परिणाम भेजता है।')],
    lostAck: [t('Drop the acknowledgement', 'पावती रोकें'),
      t('The station retries. The controller acknowledges the retry without storing a duplicate.',
        'स्टेशन फिर से भेजता है। नियंत्रक पावती देता है, लेकिन समय दोबारा दर्ज नहीं करता।')],
    interrupted: [t('Disconnect during timing', 'मापन के दौरान संपर्क तोड़ें'),
      t('The unfinished run is invalid. Reconnect and measure a new run.',
        'अधूरा मापन अमान्य है। फिर जुड़ें और नया मापन लें।')],
    stale: [t('Interrupt a pending result', 'लंबित परिणाम के बीच संपर्क तोड़ें'),
      t('The old result arrives after reconnection. The controller acknowledges it but saves only the fresh run.',
        'फिर जुड़ने पर पुराना परिणाम मिलता है। नियंत्रक पावती देता है पर केवल नया मापन दर्ज करता है।')]
  };
  const phases = {
    DOWN:t('disconnected','संपर्क टूटा'), HANDSHAKE:t('connecting','जुड़ रहे हैं'),
    UP:t('connected','जुड़े हैं'), NONE:t('no run','मापन नहीं'), IDLE:t('idle','निष्क्रिय'),
    STARTING:t('starting','आरंभ'), GOING:t('requesting timing','समय माँगा'),
    ARMED:t('camera starting','कैमरा चालू हो रहा है'), READY:t('ready','तैयार'),
    TIMING:t('timing','समय माप रहे हैं'), DONE:t('received','मिला'),
    INTERRUPTED:t('interrupted','बाधित')
  };
  const events = {
    HELLO:t('Request connection','संपर्क का अनुरोध'), HELLO_ACK:t('Allow peer','संपर्क स्वीकार'),
    STATE:t('Report status','स्थिति भेजें'), START:t('Request run','मापन का अनुरोध'),
    START_ACK:t('Accept run','मापन स्वीकार'), GO:t('Start timing','समय मापें'),
    GO_ACK:t('Confirm timing','समय की पुष्टि'), RESULT:t('Send result','परिणाम भेजें'),
    RESULT_ACK:t('Acknowledge result','पावती दें')
  };
  container.replaceChildren();
  function add(parent, tag, text) {
    const node = document.createElement(tag);
    node.textContent = text;
    parent.append(node);
    return node;
  }
  add(container, 'h3', t('Interactive protocol simulation','प्रोटोकॉल का इंटरैक्टिव अनुकरण'));
  add(container, 'p', t('Replay a Kotlin protocol test with two simulated phones. The clock, camera and connection are fixtures. No Bluetooth latency is measured.',
    'दो आभासी फ़ोन पर Kotlin परीक्षण देखें। घड़ी, कैमरा और संपर्क कृत्रिम हैं। ब्लूटूथ की गति नहीं मापी गई है।'));
  const label = add(container, 'label', t('Inject a fault ','गड़बड़ी चुनें '));
  const select = add(label, 'select', '');
  select.style.maxWidth = '100%';
  for (const [key, [title]] of Object.entries(scenarios)) add(select, 'option', title).value = key;
  const explanation = add(container, 'p', '');
  const live = add(container, 'div', '');
  live.setAttribute('role','status');
  live.setAttribute('aria-atomic','true');
  const message = add(live, 'strong', '');
  const phones = add(live, 'div', '');
  phones.className = 'grid';
  function phone(title) {
    const card = add(phones, 'div', '');
    card.className = 'card';
    add(card, 'strong', title).className = 'eyebrow';
    return add(card, 'div', '');
  }
  const student = phone(t('Student controller','विद्यार्थी नियंत्रक'));
  const camera = phone(t('Measurement station','मापन स्टेशन'));
  const record = add(live, 'p', '');
  record.className = 'note';
  const controls = add(container, 'div', '');
  controls.className = 'row';
  const history = add(container, 'details', '');
  add(history, 'summary', t('Transfer timeline','संचार का क्रम'));
  const log = add(history, 'ol', '');
  const describe = ([ms, event, seq, run]) => {
    const [side, code] = event.split(' ');
    const who = {C:t('Controller','नियंत्रक'), S:t('Station','स्टेशन'), DROP:t('Dropped','खो गया')};
    if (!code) return t('Connection lost','संपर्क टूटा');
    return [ms/1000 + t(' s',' सेकंड'), who[side], events[code],
      t('sequence ','क्रम ') + seq, run ? t('run ','मापन ') + run : ''].filter(Boolean).join(' · ');
  };
  let index = 0;
  function button(title, action) {
    const button = add(controls,'button', title);
    button.type = 'button';
    button.addEventListener('click', () => {
      if (button.getAttribute('aria-disabled') !== 'true') action();
    });
  }
  button(t('First event','पहली घटना'), () => show(0));
  button(t('Previous event','पिछली घटना'), () => show(index - 1));
  button(t('Next event','अगली घटना'), () => show(index + 1));
  button(t('Final record','अंतिम रिकॉर्ड'), () => show(Infinity));
  function show(step) {
    const rows = traces[select.value];
    index = Math.max(0, Math.min(rows.length - 1, step));
    for (const [i, button] of Array.from(controls.children).entries()) {
      button.setAttribute('aria-disabled', String(i < 2 ? index === 0 : index === rows.length - 1));
    }
    const row = rows[index];
    const [, , , , link, phase, remote, state, confirmed, pending, saved] = row;
    explanation.textContent = scenarios[select.value][1];
    message.textContent = (index+1) + '/' + rows.length + ' · ' + describe(row);
    student.textContent = [phases[link], phases[phase]].join(' · ');
    camera.textContent = [phases[remote], phases[state],
      confirmed ? t('peer confirmed','संपर्क स्वीकृत') : t('awaiting approval','स्वीकृति की प्रतीक्षा'),
      pending ? t('awaiting receipt','पावती की प्रतीक्षा') : t('no pending transfer','कोई लंबित परिणाम नहीं')].join(' · ');
    record.textContent = saved ? t('Stored once, run ','एक बार दर्ज, मापन ') + saved +
      t(' · 10 swings in 19.1 s · 1.91 s per swing',' · 19.1 सेकंड में 10 दोलन · 1.91 सेकंड प्रति दोलन')
      : t('No stored timing','समय दर्ज नहीं हुआ');
    log.replaceChildren();
    for (const event of rows.slice(0, index + 1)) add(log, 'li', describe(event));
  }
  select.addEventListener('change', () => {
    const rows = traces[select.value];
    show(rows.findIndex(row => row[1] === 'DOWN' || row[1].startsWith('DROP')));
  });
  show(0);
}
