// Executable documentation-only reference for ordering eligible alternatives.
// NOT production app logic, does not calculate thermal suitability, coverage or protection.
// Use as acceptance model, validate/integrate native Kotlin with real weather engine.
// Run: node docs/development/clothing-catalog-refinement/research-pack/rank_reference.mjs
import fs from 'node:fs';
import assert from 'node:assert/strict';
function rankEligible(candidates, profile) {
 if(profile.requiredRole && candidates.some(x=>x.requiredBaseline===true))return candidates.filter(x=>x.requiredBaseline===true).map(x=>x.id).sort();
 const clamp=(n,min,max)=>Math.min(max,Math.max(min,Number.isFinite(n)?n:min));
 const requested=new Set(profile.aestheticIds??[]);
 const colors=new Set(profile.preferredColors??[]), avoided=new Set(profile.avoidedColors??[]);
 const allow=new Set(profile.customIncludeIds??[]),deny=new Set(profile.customAvoidIds??[]);
 const preferences=new Set(profile.convenienceKeys??[]);
 const eligible=candidates.filter(c=>{
  if(!c.weatherEligible||!c.sameFunction||!c.contextEligible||!c.coverageEligible||c.available===false||deny.has(c.id)||c.confirmedAvoidedProperty)return false;
  if(c.colorsConfirmed&&c.colors.some(k=>avoided.has(k)))return false;
  if(profile.matching==="strict"&&profile.presentation!=="all"&&!allow.has(c.id)){
    const shared=c.affinity==="all";
    const matched=c.affinity===profile.presentation;
    if(!shared&&!matched)return false;
  }
  return true;
 });
 return eligible.map(c=>{
  const fit=Number.isFinite(c.existingScore)?c.existingScore:0;
  const a=(c.aesthetics??[]).filter(x=>requested.has(x)).length;
  const strength=clamp(profile.intensity??0,0,100)/100;
  const style=requested.size?Math.min(8,Math.round(8*strength*a/requested.size)):0;
  const mood=profile.moodId&&c.moods?.includes(profile.moodId)?Math.round(4*strength):0;
  const color=c.colorsConfirmed&&colors.size&&c.colors.some(x=>colors.has(x))?3:0;
  const convenience=Math.min(4,(c.confirmedConvenience??[]).filter(k=>preferences.has(k)).length);
  return {id:c.id,score:fit+style+mood+color+convenience};
 }).sort((a,b)=>b.score-a.score||(a.id<b.id?-1:a.id>b.id?1:0)).map(c=>c.id);
}
const data=JSON.parse(fs.readFileSync(new URL('./RANKING_REFERENCE_FIXTURES.json',import.meta.url),'utf8'));
for(const t of data.fixtures)assert.deepEqual(rankEligible(t.candidates,t.profile),t.expectedOrder,t.id);
console.log('Reference policy fixtures passed: '+data.fixtures.length+' (not Android test results)');
