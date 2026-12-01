import fs from 'node:fs';
const p='Z:/home/andersonfranciscato/HD/github-personal/test-personal/app/src/main/java/com/treinos/app/ui/screens/GenerateScreen.kt';
const c=fs.readFileSync(p,'utf8');
const lines=c.split('\n');
lines.forEach((l,i)=>{ if(/Perfil salvo|Gerar plano|profileSaved|profile_saved|GeneratePlan|generatePlan/i.test(l)) console.log((i+1)+': '+l.trim().slice(0,130)); });