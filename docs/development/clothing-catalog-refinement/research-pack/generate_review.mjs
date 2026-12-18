// Documentation-only reproducible catalog review. Run from repo root with Node.js.
// Usage: node docs/development/clothing-catalog-refinement/research-pack/generate_review.mjs [catalog-json-path] [output-directory]
// Outputs review candidates, never changes production data. Requires explicit output directory.
// No dependencies, no network.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
const ruleRecords=[
  [
    "thermal_underwear",
    "\\b(thermal (top|leggings|undershirt|riding shirt|riding leggings|union suit)|long underwear|long johns|thermal base|merino riding base)\\b",
    "i"
  ],
  [
    "tshirt",
    "\\b(t[ -]?shirt|tee)\\b",
    "i"
  ],
  [
    "polo",
    "\\bpolo\\b",
    "i"
  ],
  [
    "shirt_oxford",
    "\\boxford\\b.*\\bshirt\\b|\\boxford button-down\\b",
    "i"
  ],
  [
    "shirt_dress",
    "\\b(dress shirt|bib-front shirt|pleated-front shirt|french-cuff dress shirt)\\b",
    "i"
  ],
  [
    "hoodie",
    "\\bhoodie\\b",
    "i"
  ],
  [
    "sweatshirt",
    "\\bsweatshirt\\b",
    "i"
  ],
  [
    "cardigan",
    "\\bcardigan\\b",
    "i"
  ],
  [
    "sweater",
    "\\b(sweater|turtleneck|pullover)\\b",
    "i"
  ],
  [
    "fleece",
    "\\bfleece\\b",
    "i"
  ],
  [
    "denim_jeans",
    "\\bjeans\\b",
    "i"
  ],
  [
    "chinos",
    "\\bchinos\\b|\\bchino trousers\\b",
    "i"
  ],
  [
    "cargo",
    "\\bcargo (shorts|trousers|pants)\\b",
    "i"
  ],
  [
    "joggers",
    "\\b(joggers|track pants)\\b",
    "i"
  ],
  [
    "leggings",
    "\\bleggings\\b",
    "i"
  ],
  [
    "skort",
    "\\bskort\\b",
    "i"
  ],
  [
    "skirt",
    "\\bskirt\\b",
    "i"
  ],
  [
    "dress",
    "\\b(dress|gown|sundress)\\b",
    "i"
  ],
  [
    "blazer",
    "\\b(blazer|sport coat)\\b",
    "i"
  ],
  [
    "trench",
    "\\btrench\\b",
    "i"
  ],
  [
    "rain_shell",
    "\\b(rain jacket|raincoat|rain shell|waterproof shell|rain poncho)\\b",
    "i"
  ],
  [
    "wind_shell",
    "\\b(windbreaker|wind-resistant shell|wind vest)\\b",
    "i"
  ],
  [
    "boots",
    "\\bboots?\\b",
    "i"
  ],
  [
    "sneakers",
    "\\b(sneakers|trainers)\\b",
    "i"
  ],
  [
    "loafers",
    "\\bloafers\\b",
    "i"
  ],
  [
    "sandals",
    "\\b(sandals|flip-flops)\\b",
    "i"
  ]
];
const cueRecords=[
  [
    "goth",
    "\\b(leather-look fashion|heavy leather fashion jacket|velvet|lace top|lace blouse|long wool skirt|black)\\b",
    "i"
  ],
  [
    "nerd_geek",
    "\\b(oxford|cardigan|sweater vest|fair-isle|polo|pleated trousers)\\b",
    "i"
  ],
  [
    "glam",
    "\\b(satin|silk blouse|evening gown|cocktail dress|formal floor-length|patent leather|stiletto pumps|block heels|kitten heels)\\b",
    "i"
  ],
  [
    "punk",
    "\\b(denim cutoff|leather-look fashion|heavy leather fashion jacket|biker-style fashion jacket|lace-up casual boots|denim mini skirt)\\b",
    "i"
  ],
  [
    "grunge",
    "\\b(flannel|relaxed jeans|oversized hoodie|denim cutoff|lace-up casual boots)\\b",
    "i"
  ],
  [
    "techwear",
    "\\b(cargo trousers|utility trousers|cargo shorts|lightweight cargo|softshell|technical|lightweight joggers)\\b",
    "i"
  ],
  [
    "old_money",
    "\\b(oxford|chinos|dress trousers|linen trousers|cardigan|penny loafers|dress loafers|blazer|trench coat|cashmere)\\b",
    "i"
  ],
  [
    "bohemian",
    "\\b(tiered|maxi skirt|wrap skirt|loose long-sleeve summer|palazzo|tunic|wide-leg linen)\\b",
    "i"
  ],
  [
    "rocker_metalhead",
    "\\b(leather-look fashion|heavy leather fashion jacket|biker-style fashion jacket|denim cutoff|lace-up casual boots)\\b",
    "i"
  ],
  [
    "minimalist",
    "\\b(crew-neck t-shirt|poplin dress shirt|chinos|straight-leg jeans|plain|simple)\\b",
    "i"
  ],
  [
    "retro_vintage",
    "\\b(flared jeans|high-rise jeans|high-rise trousers|cuban-collar|fair-isle|penny loafers|pleated midi skirt|corduroy|wrap dress)\\b",
    "i"
  ],
  [
    "gorpcore",
    "\\b(cargo|fleece|trail footwear|softshell|windbreaker|utility trousers)\\b",
    "i"
  ],
  [
    "cyberpunk",
    "\\b(leather-look fashion|metallic|technical|utility trousers)\\b",
    "i"
  ],
  [
    "hip_hop",
    "\\b(oversized hoodie|wide-leg jeans|cargo trousers|track pants|sneakers)\\b",
    "i"
  ],
  [
    "cottagecore",
    "\\b(tiered dress|smocked sundress|puff-sleeve|cardigan|long loose|floral)\\b",
    "i"
  ],
  [
    "dark_academia",
    "\\b(oxford|pleated trousers|wool trousers|corduroy|fair-isle|cardigan|penny loafers|turtleneck|pleated midi skirt)\\b",
    "i"
  ],
  [
    "k_fashion",
    "\\b(oversized hoodie|wide-leg trousers|longline cardigan|pleated trousers|pleated mini skirt)\\b",
    "i"
  ],
  [
    "preppy",
    "\\b(polo|oxford|chinos|cardigan|fair-isle|penny loafers|tennis skort|pleated shorts)\\b",
    "i"
  ],
  [
    "military_inspired",
    "\\b(cargo trousers|utility trousers|utility coveralls|cargo shorts)\\b",
    "i"
  ],
  [
    "luxury_casual",
    "\\b(cashmere|silk blouse|linen trousers|cardigan|dress loafers|relaxed summer office)\\b",
    "i"
  ],
  [
    "y2k",
    "\\b(cropped cardigan|crop top|bootcut jeans|mini skirt|wide-leg jeans|cropped vest)\\b",
    "i"
  ],
  [
    "western",
    "\\b(bootcut jeans|denim jacket|denim shirt|cowboy|western)\\b",
    "i"
  ],
  [
    "biker",
    "\\b(biker-style fashion jacket|heavy leather fashion jacket|leather-look fashion trousers|lace-up casual boots)\\b",
    "i"
  ],
  [
    "steampunk",
    "\\b(frock coat|waistcoat|high-neck blouse|turtleneck|lace-up casual boots)\\b",
    "i"
  ],
  [
    "streetwear",
    "\\b(oversized hoodie|cargo trousers|wide-leg jeans|sneakers|denim cutoff)\\b",
    "i"
  ],
  [
    "classic",
    "\\b(oxford|chinos|dress trousers|trench coat|cardigan|penny loafers|straight-leg jeans)\\b",
    "i"
  ],
  [
    "athleisure",
    "\\b(joggers|track pants|stretch leggings|sweatshirt|hoodie|athletic jersey|performance t-shirt)\\b",
    "i"
  ],
  [
    "resort",
    "\\b(linen shorts|linen trousers|sundress|guayabera|cuban-collar|flat sandals)\\b",
    "i"
  ],
  [
    "business_formal",
    "\\b(dress trousers|dress shirt|tuxedo trousers|formal pleated-front|formal patent leather|oxford shoes|blazer|french-cuff)\\b",
    "i"
  ],
  [
    "traditional",
    "\\b(kilt|dhoti|lungi|jubba|sherwani|shalwar|abaya|jilbab|sari outfit|hijab)\\b",
    "i"
  ],
  [
    "business_casual",
    "\\b(oxford|chinos|dress trousers|polo|dress flats|cardigan|blazer)\\b",
    "i"
  ],
  [
    "sporty",
    "\\b(joggers|track pants|athletic jersey|sneakers|performance t-shirt|tennis skort)\\b",
    "i"
  ],
  [
    "romantic_aesthetic",
    "\\b(wrap dress|tiered dress|puff-sleeve|silk blouse|satin blouse|lace top|fit-and-flare dress)\\b",
    "i"
  ]
];
function generateAudit(items,rules,cues) {
 const counts=(arr,fn)=>{let o={};for(const x of arr){let k=fn(x);o[k]=(o[k]??0)+1}return o};
 const slug=x=>x.toLowerCase().replace(/[^a-z0-9]+/g,"_").replace(/^_|_$/g,"");
 const normal=x=>x.toLowerCase().normalize("NFKC").replace(/[^\p{L}\p{N}]+/gu," ").trim();
 const note=/not |unknown|inspect|requires|claim|confirmed|performance|preferred|coverage|migration/i;
 const byAlias=new Map();
 for(const x of items)for(const n of [x.name,...(x.style?.aliases??[])]){let k=normal(n);if(!byAlias.has(k))byAlias.set(k,new Set());byAlias.get(k).add(x.id)}
 let aliasCollisions=[...byAlias].filter(([k,v])=>v.size>1).map(([term,v])=>({term,ids:[...v].sort()}));
 let rows=[], candidates=[], notes=[];
 const safetyKeys=["water","wind","uv","upf","reflectivity","traction"];
 const props=["insulation","breathability","moisture","wind","water","layering","uv","upf","quick_drying","reflectivity","traction"];
 const reviewedActivity=new Set(["thermal-top","thermal-leggings","fleece-midlayer","light-sweater","shorts","everyday-trousers","long-sleeve-shirt","breathable-everyday-shirt","light-everyday-jacket"]);
 for(const x of items){
  const s=x.style??null, name=x.name, flags=[];
  const nonOrdinary=x.role!=="COMFORT"||x.id.startsWith("moto-")||x.category==="EQUIPMENT"||(x.uses.length&&!reviewedActivity.has(x.id))||safetyKeys.some(k=>x[k]!=null);
  const familyCategories={thermal_underwear:["BASE","LOWER"],tshirt:["BASE"],polo:["BASE"],shirt_oxford:["BASE"],shirt_dress:["BASE"],hoodie:["MIDDLE","BASE"],sweatshirt:["MIDDLE"],cardigan:["MIDDLE"],sweater:["MIDDLE","BASE"],fleece:["MIDDLE"],denim_jeans:["LOWER"],chinos:["LOWER"],cargo:["LOWER"],joggers:["LOWER"],leggings:["LOWER"],skort:["LOWER"],skirt:["LOWER"],dress:["BASE"],blazer:["OUTER","MIDDLE"],trench:["OUTER"],rain_shell:["OUTER"],wind_shell:["OUTER"],boots:["FOOTWEAR"],sneakers:["FOOTWEAR"],loafers:["FOOTWEAR"],sandals:["FOOTWEAR"]}; 
  const familyPattern=nonOrdinary?null:rules.find(([id,regex])=>familyCategories[id]?.includes(x.category)&&regex.test(name));
  // The subgroup is a classification suggestion, NOT substitution authorization; category prevents collisions.
  let family=x.category.toLowerCase()+":"+(familyPattern?familyPattern[0]:slug(x.subcategory));
  if(x.id==="thermal-leggings"||x.id==="thermal-top"||x.id==="style-long-underwear-bottoms")family=x.id==="thermal-top"?"base:thermal_underwear":"lower:thermal_underwear";
  else if(x.id==="moto-thermal-riding-leggings")family="base:thermal_underwear";
  const baselineSlots=s?.slots??[];
  let proposedSlot=baselineSlots.join("|")||"REVIEW";
  if(x.id==="thermal-leggings")proposedSlot="lower_underlayer";
  if(x.id==="moto-thermal-riding-leggings")proposedSlot="lower_underlayer";
  if(x.id==="thermal-top")proposedSlot="upper_underlayer";
  if(!s)flags.push("missing_style_metadata");
  if(!x.layering&&baselineSlots.length===0)flags.push("layer_role_review");
  if(nonOrdinary)flags.push("retain_baseline_activity_or_protection");
  if(s&&s.slots.some(t=>!["upper_primary","lower_primary","upper_middle","upper_outer","lower_outer","feet","feet_underlayer","head","accessories"].includes(t)))flags.push("special_slot_context_review");
  if(s&&s.context!=="everyday")flags.push("context_restricted");
  if(proposedSlot!==baselineSlots.join("|")&&proposedSlot!=="REVIEW")flags.push("proposed_layer_clarification");
  if(s?.material_hints?.some(h=>note.test(h)))flags.push("non_material_hint_note");
  if(s?.material_hints?.length&&s.material_hints.filter(h=>!note.test(h)).length)flags.push("material_hint_not_confirmed_composition");
  const collisions=aliasCollisions.filter(c=>c.ids.includes(x.id)).map(c=>c.term);
  if(collisions.length)flags.push("ambiguous_alias");
  let candidateAesthetics=[];
  if(s && !nonOrdinary && s.context==="everyday" && x.role==="COMFORT" && ["BASE","MIDDLE","OUTER","LOWER","FOOTWEAR","SOCKS","ACCESSORY"].includes(x.category)){
    candidateAesthetics=cues.filter(([,regex])=>regex.test(name)).map(([id])=>id);
    const mapped={"streetwear":"streetwear","minimalist":"minimalist","vintage":"retro_vintage","classic_elegant":"classic","resort_beach":"resort","traditional":"traditional","business_casual":"business_casual"};
    for(const legacy of s.styles){let id=mapped[legacy];if(id&&!candidateAesthetics.includes(id))candidateAesthetics.push(id)}
    // Exclude reserved mixed-component/underwear/sleep/swim categories from fashion automatic candidates.
    if(s.slots.some(t=>/underwear|component_set|swim|overlay/.test(t))){candidateAesthetics=[];}
    candidateAesthetics.sort();
  }
  if(candidateAesthetics.length)candidates.push({id:x.id,proposed_aesthetic_ids:candidateAesthetics,source:"catalog_name_and_legacy_style_heuristic",status:"review_required_not_runtime_verified"});
  for(const hint of s?.material_hints??[])if(note.test(hint))notes.push({id:x.id,legacy_value:hint,proposal:"preserve_as_review_note_not_material",status:"review_required"});
  rows.push({id:x.id,name,category:x.category,subcategory:x.subcategory,role:x.role,activity_uses:x.uses.join("|"),baseline_affinity:s?.affinity??"UNKNOWN",baseline_context:s?.context??"UNKNOWN",baseline_slots:baselineSlots.join("|"),baseline_layer:x.layering??"UNKNOWN",family_candidate:family,proposed_display_slot:proposedSlot,weight_hint:s?.weight??"UNKNOWN",season_tags:s?.season?.join("|")??"",legacy_styles:s?.styles?.join("|")??"",material_hints:s?.material_hints?.join("|")??"",known_legacy_fields:props.filter(k=>x[k]!=null).join("|"),guardrail:nonOrdinary?"KEEP_BASELINE_PROTECTION_OR_ACTIVITY":"REVIEW_ORDINARY_ONLY",candidate_aesthetic_ids:candidateAesthetics.join("|"),review_flags:flags.join("|"),disposition:"REVIEW_REQUIRED"});
 }
 const summary={total:items.length,uniqueIds:new Set(items.map(x=>x.id)).size,category:counts(items,x=>x.category),role:counts(items,x=>x.role),affinity:counts(items,x=>x.style?.affinity??"UNKNOWN"),styleContexts:counts(items.filter(x=>x.style),x=>x.style.context),layerProperty:counts(items,x=>x.layering??"UNKNOWN"),legacyFieldsNonNull:Object.fromEntries(props.map(k=>[k,items.filter(x=>x[k]!=null).length])),familyCandidates:counts(rows,x=>x.family_candidate),protectionOrActivityReviewRows:rows.filter(x=>x.guardrail==="KEEP_BASELINE_PROTECTION_OR_ACTIVITY").length,affinityCandidateRows:candidates.length,aestheticCandidateCounts:counts(candidates.flatMap(x=>x.proposed_aesthetic_ids),x=>x),nonMaterialHintRows:new Set(notes.map(x=>x.id)).size,nonMaterialHintValues:notes.length,aliasCollisions,explicitLayerClarificationIds:rows.filter(x=>x.review_flags.includes("proposed_layer_clarification")).map(x=>x.id)};
 return {rows,candidates,notes,summary};
}
const csv=(r)=>{let keys=Object.keys(r[0]);return [keys,...r.map(x=>keys.map(k=>Array.isArray(x[k])?x[k].join("|"):x[k]??""))].map(row=>row.map(v=>`"${String(v).replaceAll('"','""')}"`).join(",")).join("\n")+"\n"};
const input=process.argv[2]??'app/src/main/assets/catalog.json';
const output=process.argv[3];
if(!output)throw new Error('Supply a fresh review output directory; production assets must remain untouched.');
if(path.resolve(output).startsWith(path.resolve('app')+path.sep)||path.resolve(output)===path.resolve('app'))throw new Error('Do not write into application tree.');
const raw=fs.readFileSync(input);
const doc=JSON.parse(raw.toString('utf8'));
const blob=crypto.createHash('sha1').update('blob '+raw.length+'\0').update(raw).digest('hex');
const result=generateAudit(doc.items,ruleRecords.map(([k,s,f])=>[k,new RegExp(s,f)]),cueRecords.map(([k,s,f])=>[k,new RegExp(s,f)]));
if(result.summary.total!==result.summary.uniqueIds)throw new Error('Duplicate IDs in source');
fs.mkdirSync(output,{recursive:true});
const write=(name,data)=>fs.writeFileSync(path.join(output,name),data,{flag:'wx'});
write('CATALOG_REVIEW_797.csv',csv(result.rows));
write('AESTHETIC_CANDIDATES.csv',csv(result.candidates));
write('MATERIAL_HINT_REVIEW.csv',csv(result.notes));
write('CATALOG_AUDIT_SUMMARY.json',JSON.stringify({catalogBlob:blob,method:'Computed review candidates only',...result.summary},null,2)+'\n');
console.log(JSON.stringify({catalogBlob:blob,records:result.summary.total,aestheticCandidateRows:result.candidates.length,notes:result.notes.length}));
