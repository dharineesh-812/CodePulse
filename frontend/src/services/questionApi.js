import coreApi from './coreApi';

export async function getDailyQuestions() {
  const res = await coreApi.get('/api/questions/daily');
  return res.data;
}

export async function getLeetCodeDaily() {
  const res = await coreApi.get('/api/questions/daily/leetcode');
  return res.data;
}

export async function getGeeksForGeeksDaily() {
  const res = await coreApi.get('/api/questions/daily/geeksforgeeks');
  return res.data;
}
