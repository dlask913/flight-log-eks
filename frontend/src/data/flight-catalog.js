// UI 미리보기용 목록. API 연결 시 /api/catalog 응답으로 교체합니다.
export const airlines = [
  { label: '대한항공', value: 'KE' },
  { label: '아시아나항공', value: 'OZ' },
  { label: '제주항공', value: '7C' },
  { label: '진에어', value: 'LJ' },
  { label: '티웨이항공', value: 'TW' },
  { label: '에어부산', value: 'BX' },
  { label: '에어서울', value: 'RS' },
  { label: '전일본공수 (ANA)', value: 'NH' },
  { label: '일본항공 (JAL)', value: 'JL' },
  { label: '싱가포르항공', value: 'SQ' },
]

export const airports = [
  { code: 'ICN', city: '서울', name: '인천국제공항' },
  { code: 'GMP', city: '서울', name: '김포국제공항' },
  { code: 'CJU', city: '제주', name: '제주국제공항' },
  { code: 'PUS', city: '부산', name: '김해국제공항' },
  { code: 'NRT', city: '도쿄', name: '나리타국제공항' },
  { code: 'HND', city: '도쿄', name: '하네다공항' },
  { code: 'KIX', city: '오사카', name: '간사이국제공항' },
  { code: 'FUK', city: '후쿠오카', name: '후쿠오카공항' },
  { code: 'TPE', city: '타이베이', name: '타오위안국제공항' },
  { code: 'SIN', city: '싱가포르', name: '창이공항' },
  { code: 'BKK', city: '방콕', name: '수완나품공항' },
  { code: 'CDG', city: '파리', name: '샤를드골공항' },
  { code: 'LHR', city: '런던', name: '히스로공항' },
  { code: 'JFK', city: '뉴욕', name: '존 F. 케네디국제공항' },
  { code: 'LAX', city: '로스앤젤레스', name: '로스앤젤레스국제공항' },
].map((airport) => ({ ...airport, label: `${airport.code} · ${airport.city} ${airport.name}` }))

// 백엔드 SeatClass enum과 동일한 값입니다.
export const seatClasses = [
  { value: 'ECONOMY', label: '일반석', english: 'Economy', icon: 'airline_seat_recline_normal' },
  {
    value: 'BUSINESS',
    label: '비즈니스석',
    english: 'Business',
    icon: 'airline_seat_recline_extra',
  },
  { value: 'FIRST', label: '일등석', english: 'First', icon: 'airline_seat_flat' },
]
export function airportCity(code) {
  return airports.find((airport) => airport.code === code)?.city ?? '도시 선택'
}
export function seatLabel(value) {
  return seatClasses.find((seat) => seat.value === value)?.label ?? '좌석 선택'
}
