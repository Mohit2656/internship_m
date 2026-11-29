const { test } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs"), path = require("node:path"), ts = require("typescript");
function load(relative, imports={}) { const module={exports:{}}; const source=fs.readFileSync(path.join(__dirname,"..",relative),"utf8"); const compiled=ts.transpileModule(source,{compilerOptions:{jsx:ts.JsxEmit.ReactJSX,module:ts.ModuleKind.CommonJS,target:ts.ScriptTarget.ES2020,esModuleInterop:true}}).outputText; new Function("require","module","exports",compiled)(name=>Object.hasOwn(imports,name)?imports[name]:require(name),module,module.exports); return module.exports; }
const location=load("lib/workplace-location.ts"), links=load("components/LocationMapLink.tsx");
const nodes=tree=>!tree||typeof tree!=="object"?[]:[tree,...[tree.props?.children].flat(Infinity).flatMap(nodes)];
const text=tree=>tree==null||typeof tree==="boolean"?"":typeof tree!=="object"?String(tree):[tree.props?.children].flat(Infinity).map(text).join("");
const button=(tree,label)=>nodes(tree).find(node=>node.type==="button"&&text(node)===label);
function harness(initial={}) { const states=[],effects=[],selections=[],pending=[]; let cursor=0; const hooks={useState(value){const i=cursor++;if(!(i in states))states[i]=typeof value==="function"?value():value;return[states[i],next=>{states[i]=typeof next==="function"?next(states[i]):next}]},useEffect(effect){effects.push(effect)}}; const props={value:null,address:"TCS MIHAN Nagpur",name:"TCS",onSelect:value=>selections.push(value),onPendingChange:value=>pending.push(value),...initial}; const {OpenStreetMapWorkplacePicker}=load("components/OpenStreetMapWorkplacePicker.tsx",{react:hooks,"@/lib/workplace-location":location,"@/components/LocationMapLink":links}); return {selections,render(){cursor=0;const tree=OpenStreetMapWorkplacePicker(props);effects.splice(0).forEach(effect=>effect());return tree}}; }
test("student coordinate form contains no embedded map or device-location controls",()=>{const tree=harness().render();assert.doesNotMatch(text(tree),/Center map|Leaflet|OpenStreetMap/);assert.equal(nodes(tree).filter(node=>node.props?.inputMode==="decimal").length,2);});
test("entered coordinates open the exact Google Maps query and require confirmation",()=>{const h=harness();let tree=h.render();const fields=nodes(tree).filter(node=>node.props?.inputMode==="decimal");fields[0].props.onChange({target:{value:"21.112347"}});fields[1].props.onChange({target:{value:"79.071753"}});tree=h.render();button(tree,"Use coordinates").props.onClick();tree=h.render();const linkComponent=nodes(tree).find(node=>node.type===links.LocationMapLink);const link=linkComponent.type(linkComponent.props);assert.match(link.props.href,/query=21.112347%2C79.071753/);assert.equal(link.props.target,"_blank");button(tree,"Confirm workplace location").props.onClick();assert.deepEqual(h.selections.at(-1),{name:"TCS",placeId:null,address:"TCS MIHAN Nagpur",latitude:21.112347,longitude:79.071753});});
test("invalid coordinates cannot be used",()=>{const h=harness();let tree=h.render();const fields=nodes(tree).filter(node=>node.props?.inputMode==="decimal");fields[0].props.onChange({target:{value:"91"}});fields[1].props.onChange({target:{value:"181"}});tree=h.render();button(tree,"Use coordinates").props.onClick();tree=h.render();assert.match(text(tree),/valid latitude/);assert.equal(h.selections.at(-1),null);});
test("auto-fetch populates latitude and longitude and requires confirmation", t => {
  const prev = Object.getOwnPropertyDescriptor(globalThis, "navigator");
  Object.defineProperty(globalThis, "navigator", { configurable: true, value: { geolocation: {
    getCurrentPosition(success) { success({ coords: { latitude: 21.0079391, longitude: 79.0494834 } }); }
  } } });
  t.after(() => { if (prev) Object.defineProperty(globalThis, "navigator", prev); else delete globalThis.navigator; });
  const h = harness(); let tree = h.render();
  button(tree, "Auto-fetch location").props.onClick();
  tree = h.render();
  const fields = nodes(tree).filter(node => node.props?.inputMode === "decimal");
  assert.equal(fields[0].props.value, "21.007939");
  assert.equal(fields[1].props.value, "79.049483");
  const linkComponent = nodes(tree).find(node => node.type === links.LocationMapLink);
  const link = linkComponent.type(linkComponent.props);
  assert.match(link.props.href, /query=21.007939%2C79.049483/);
  assert.equal(h.selections.at(-1), null);
  button(tree, "Confirm workplace location").props.onClick();
  assert.deepEqual(h.selections.at(-1), { name: "TCS", placeId: null, address: "TCS MIHAN Nagpur", latitude: 21.007939, longitude: 79.049483 });
});
