// core 관리자 화면 공통: div 로 만든 버튼(role="button")을 키보드로도 누를 수 있게 한다.
document.addEventListener("keydown", function (event) {
  if (event.key !== "Enter" && event.key !== " ") return;
  const target = event.target;
  if (!(target instanceof HTMLElement) || !target.matches('div[role="button"][tabindex]')) return;
  event.preventDefault();
  target.click();
});
