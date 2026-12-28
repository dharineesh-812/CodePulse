import coreApi from './coreApi';

export async function verifyLeetCodeUsername() {
  const res = await coreApi.post('/api/student/leetcode/verify');
  return res.data;
}

export async function getLeetCodeStats() {
  const res = await coreApi.get('/api/student/leetcode/stats');
  return res.data;
}
