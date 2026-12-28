import coreApi from './coreApi';

export async function getStudentMentor() {
  const res = await coreApi.get('/api/student/mentor');
  return res.data;
}

export async function requestMentor(mentorEmail) {
  const res = await coreApi.post('/api/student/mentor/request', { mentorEmail });
  return res.data;
}

export async function cancelMentorRequest(requestId) {
  const res = await coreApi.delete(`/api/student/mentor/requests/${requestId}`);
  return res.data;
}

export async function removeCurrentMentor() {
  const res = await coreApi.delete('/api/student/mentor');
  return res.data;
}

export async function getStudentMentorHistory(page = 0, size = 10) {
  const res = await coreApi.get('/api/student/mentor/history', { params: { page, size } });
  return res.data;
}

export async function getMentorRequests(page = 0, size = 10) {
  const res = await coreApi.get('/api/mentor/requests', { params: { page, size } });
  return res.data;
}

export async function acceptMentorRequest(requestId) {
  const res = await coreApi.patch(`/api/mentor/requests/${requestId}/accept`);
  return res.data;
}

export async function rejectMentorRequest(requestId) {
  const res = await coreApi.patch(`/api/mentor/requests/${requestId}/reject`);
  return res.data;
}

export async function getAssignedStudents({ search = '', page = 0, size = 10 } = {}) {
  const res = await coreApi.get('/api/mentor/students', { params: { search, page, size } });
  return res.data;
}

export async function getAssignedStudentDetails(studentId) {
  const res = await coreApi.get(`/api/mentor/students/${studentId}`);
  return res.data;
}

export async function endMentorshipAsMentor(studentId) {
  const res = await coreApi.delete(`/api/mentor/students/${studentId}`);
  return res.data;
}
