package miniproject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.json.JSONObject;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class main_controller {	
	
	@Resource(name="md_choice_DAO")
	public md_choice_DAO md_dao;

	@Resource(name="web_info_DAO")
	public web_info_DAO web_dao;

	@Resource(name="type_info_DAO")
	public type_info_DAO type_dao;
	
	@Resource(name="membership_DAO")
	public membership_DAO mem_dao;
	
	@Resource(name="counsel_DAO")
	public counsel_DAO counsel_dao;
	
	@Resource(name="reservation_DAO")
	public reservation_DAO reserve_dao;
	
	// 카카오 로그인 설정
	private final String KAKAO_REST_KEY = "b5a2f4f5a5bf678416c41fb0aa12233e";
	private final String KAKAO_SECRET = "FacgNwRoNSMbwzggHzSU8cVg5HkKp2rb";
	private final String KAKAO_REDIRECT = "http://localhost:8080/miniproject/realty/kakao_login.do";
	
	// 비밀번호 암호화 (BCrypt)
	private final BCryptPasswordEncoder pw_encoder = new BCryptPasswordEncoder();
	
	PrintWriter pw = null;
	
	// 메인 화면
	@GetMapping("/realty/index.do")
	public String index(Model m) {
		// 추천 분양 매물 정보
		List<md_choice_DTO> mdList = this.md_dao.mdchoice_select();
		m.addAttribute("mdList", mdList);
		
		// 카피라이터
		web_info_DTO copyright = this.web_dao.web_info_select();
		m.addAttribute("copyright", copyright);
		
		// 금주 분양 매물 정보
		List<type_info_DTO> typeList = this.type_dao.type_info_select();
		m.addAttribute("typeList", typeList);
		
		return null;
	}
	
	// 로그인 화면
	@GetMapping("/realty/login.do")
	public String login(Model m) {
		
		return null;
	}
	
	// 회원가입 화면
	@GetMapping("/realty/member_join.do")
	public String member_join() {
		
		return null;
	}
	
	// 이메일 중복체크
	@PostMapping("/realty/email_ck.do")
	public String email_ck(@RequestParam(name = "memail") String memail, ServletResponse res) {
		
		try {
			this.pw = res.getWriter();
			
			String result = this.mem_dao.email_check(memail);
			// System.out.println(result);
			
			if(result == null || result.equals("0")) {
				this.pw.write("ok");
			}
			else {
				this.pw.write("no");
			}
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		// System.out.println(memail);
		
		return null;
	}
	
	// 회원가입
	@PostMapping("realty/member_joinok.do")
	public String member_joinok(membership_DTO dto, HttpSession session, ServletResponse res) {
		res.setContentType("text/html; charset=utf-8");
		
		// 마케팅 수신 동의 미선택 시 -> N
		if(dto.getMag4() == null) {
			dto.setMag4("N");
		}
		
		// 카카오 가입이면 이메일은 카카오에서 받은 값으로 고정 (화면에서 바꿔 보내도 무시)
		String kakao_email = (String)session.getAttribute("kakao_email");
		
		if(kakao_email != null) {
			dto.setMemail(kakao_email);
		}
		
		try {
			this.pw = res.getWriter();
			
			dto.setMpass(this.pw_encoder.encode(dto.getMpass()));	// 비밀번호 암호화
			
			int result = this.mem_dao.insert_mem(dto);
			
			if(result > 0) {
				if(kakao_email != null) {	// 카카오 가입 -> 바로 로그인
					session.removeAttribute("kakao_email");
					session.removeAttribute("kakao_name");
					session.setAttribute("memail", dto.getMemail());
					session.setAttribute("mname", dto.getMname());
					session.setAttribute("mtel", dto.getMtel());
					
					this.pw.write("<script>alert('회원가입이 완료되었습니다.'); location.href='./index.do';</script>");
					
				}
				else {
					this.pw.write("<script>alert('회원가입이 완료되었습니다.'); location.href='./login.do';</script>");
				}
			}
			else {
				this.pw.write("<script>alert('회원가입에 실패했습니다. 다시 시도해주세요.'); history.go(-1);</script>");
			}
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 로그인
	@PostMapping("/realty/loginok.do")
	public String loginok(@RequestParam(name = "lemail") String lemail,
							@RequestParam(name = "lpass") String lpass,
							HttpSession session, ServletResponse res) {
		res.setContentType("text/html; charset=utf-8");
		
		membership_DTO dto = new membership_DTO();
		dto.setMemail(lemail);
		dto.setMpass(lpass);
		
		try {
			this.pw = res.getWriter();
			
			// 이메일로 회원 조회 -> 비밀번호는 BCrypt로 비교
			membership_DTO member = this.mem_dao.select_mem_email(lemail);
			
			if(member != null && this.pw_encoder.matches(lpass, member.getMpass())) {
				// 로그인 성공 -> 세션 저장
				session.setAttribute("memail", member.getMemail());
				session.setAttribute("mname", member.getMname());
				session.setAttribute("mtel", member.getMtel());
				
				this.pw.write("<script>alert('" + member.getMname() + "님 환영합니다.'); location.href='./index.do';</script>");
			}
			else {
				this.pw.write("<script>alert('이메일 또는 비밀번호가 일치하지 않습니다.'); history.go(-1);</script>");
			}
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 로그아웃
	@GetMapping("/realty/logout.do")
	public String logout(HttpSession session, ServletResponse res) {
		res.setContentType("text/html; charset=utf-8");
		session.invalidate();	// 세션 전체 삭제
		
		try {
			this.pw = res.getWriter();
			this.pw.write("<script>alert('로그아웃 되었습니다.'); location.href='./index.do';</script>");
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 카카오 로그인 시작 -> 카카오 로그인 화면으로 이동
	@GetMapping("/realty/kakao_start.do")
	public String kakao_start() throws Exception {
		String url = "https://kauth.kakao.com/oauth/authorize"
				+ "?client_id=" + KAKAO_REST_KEY
				+ "&redirect_uri=" + URLEncoder.encode(KAKAO_REDIRECT, "UTF-8")
				+ "&response_type=code";
		
		return "redirect:" + url;
	}
	
	// 카카오 로그인 처리 (카카오가 code를 붙여서 이 주소로 돌려보냄)
	@GetMapping("/realty/kakao_login.do")
	public String kakao_login(@RequestParam(name = "code", defaultValue = "") String code,
			@RequestParam(name = "error", defaultValue = "") String error,
			HttpSession session, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			// 사용자가 동의 화면에서 취소한 경우
			if(!error.equals("") || code.equals("")) {
				this.pw.write("<script>alert('카카오 로그인이 취소되었습니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 1. 인가 코드 -> 액세스 토큰
			String token_body = "grant_type=authorization_code"
					+ "&client_id=" + KAKAO_REST_KEY
					+ "&redirect_uri=" + URLEncoder.encode(KAKAO_REDIRECT, "UTF-8")
					+ "&code=" + code;
			
			if(!KAKAO_SECRET.equals("")) {
				token_body += "&client_secret=" + KAKAO_SECRET;
			}
			
			String token_json = this.kakao_http("https://kauth.kakao.com/oauth/token", null, token_body);
			String access_token = new JSONObject(token_json).getString("access_token");
			
			// 2. 액세스 토큰 -> 카카오 회원정보 (이메일, 닉네임)
			String user_json = this.kakao_http("https://kapi.kakao.com/v2/user/me", access_token, null);
			JSONObject account = new JSONObject(user_json).getJSONObject("kakao_account");
			String kemail = account.optString("email", "");
			JSONObject profile = account.optJSONObject("profile");
			String kname = (profile != null) ? profile.optString("nickname", "") : "";
			
			if(kemail.equals("")) {	// 이메일 동의를 안 한 경우
				this.pw.write("<script>alert('카카오계정 이메일 제공에 동의해야 로그인할 수 있습니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 인증되지 않은 카카오 이메일은 사용 불가 (남의 이메일로 로그인하는 것을 방지)
			if(!account.optBoolean("is_email_verified", false) || !account.optBoolean("is_email_valid", false)) {
				this.pw.write("<script>alert('카카오계정 이메일 인증이 완료되지 않았습니다. 카카오계정에서 이메일 인증 후 다시 시도해주세요.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 3. 회원인지 확인
			membership_DTO member = this.mem_dao.select_mem_email(kemail);
			
			if(member != null) {	// 기존 회원 -> 바로 로그인
				session.setAttribute("memail", member.getMemail());
				session.setAttribute("mname", member.getMname());
				session.setAttribute("mtel", member.getMtel());
				this.pw.write("<script>alert('" + member.getMname() + "님 환영합니다.'); location.href='./index.do';</script>");
			}
			else {	// 신규 -> 회원가입 화면으로 (카카오 정보 세션에 임시 저장)
				session.setAttribute("kakao_email", kemail);
				session.setAttribute("kakao_name", kname);
				this.pw.write("<script>alert('카카오 회원정보를 확인했습니다. 추가 정보를 입력해 가입을 완료해주세요.'); location.href='./member_join.do';</script>");
			}
		}
		catch (Exception e) {
			System.out.println(e);
			this.pw.write("<script>alert('카카오 로그인 중 오류가 발생했습니다.'); location.href='./login.do';</script>");
		}
		
		return null;
	}
	
	// 카카오 API 요청 공통 함수 (token이 있으면 GET + 인증헤더, body가 있으면 POST)
	private String kakao_http(String url, String token, String body) throws Exception {
		HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
		conn.setRequestMethod(body != null ? "POST" : "GET");
		conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=utf-8");
		
		if(token != null) {
			conn.setRequestProperty("Authorization", "Bearer " + token);
		}
		
		if(body != null) {
			conn.setDoOutput(true);
			OutputStream os = conn.getOutputStream();
			os.write(body.getBytes("UTF-8"));
			os.close();
		}
		
		int status = conn.getResponseCode();
		InputStream is = (status < 400) ? conn.getInputStream() : conn.getErrorStream();
		BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
		StringBuilder sb = new StringBuilder();
		String line;
		
		while((line = br.readLine()) != null) {
			sb.append(line);
		}
		
		br.close();
		
		if(status >= 400) {	// 카카오 에러 내용을 콘솔에서 볼 수 있게
			throw new Exception("카카오 API 오류 (" + status + ") : " + sb.toString());
		}
		
		return sb.toString();
	}
	
	// 이메일 찾기 화면
	@GetMapping("/realty/email_search.do")
	public String email_search() {
		
		return null;
	}
	
	// 이메일 찾기 결과
	@PostMapping("/realty/search_myinfo.do")
	public String search_myinfo(membership_DTO dto, Model m) {
		String memail = this.mem_dao.email_search(dto);
		m.addAttribute("memail", memail);
		
		return null;
	}
	
	// 비밀번호 찾기 화면
	@GetMapping("/realty/passwd_search.do")
	public String passwd_search() {
		
		return null;
	}
	
	// 비밀번호 찾기 (회원 확인)
	@PostMapping("/realty/search_mypass.do")
	public String search_mypass(membership_DTO dto, HttpSession session, ServletResponse res) {
		res.setContentType("text/html; charset=utf-8");
		
		String memail = this.mem_dao.passwd_search(dto);
		
		if(memail == null) {
			try {
				this.pw = res.getWriter();
				this.pw.write("<script>alert('가입하신 정보는 확인 되지 않습니다.'); history.go(-1);</script>");
			}
			catch(Exception e) {
				System.out.println(e);
			}
			
			return null;
		}
		
		// 확인된 이메일 세션 저장(비밀번호 변경 시 사용)
		session.setAttribute("pw_email", memail);
		return "realty/search_mypass";
	}
	
	// 비밀번호 변경
	@PostMapping("/realty/mypass_change.do")
	public String mypass_change(@RequestParam(name = "mpass") String mpass, HttpSession session, ServletResponse res) {
		res.setContentType("text/html; charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			String memail = (String)session.getAttribute("pw_email");
			
			if(memail == null) {	// 회원 확인 없이 접근한 경우
				this.pw.write("<script>alert('잘못된 접근입니다.'); location.href='./passwd_search.do';</script>");
				
				return null;	
			}
			
			membership_DTO dto = new membership_DTO();
			dto.setMemail(memail);
			dto.setMpass(this.pw_encoder.encode(mpass));	// 비밀번호 암호화
			
			int result = this.mem_dao.passwd_update(dto);
			
			if(result > 0) {
				session.removeAttribute("pw_email");
				
				this.pw.write("<script>alert('비밀번호가 변경되었습니다.'); location.href='./login.do';</script>");
			}
			else {
				this.pw.write("<script>alert('비밀번호 변경에 실패했습니다.'); history.go(-1);</script>");
			}
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 상담신청 화면
	@GetMapping("/realty/counsel.do")
	public String counsel(HttpSession session, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		if(session.getAttribute("memail") == null) {	// 비로그인
			try {
				this.pw = res.getWriter();
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
			}
			catch (Exception e) {
				System.out.println(e);
			}
			
			return null;
		}
		
		return "realty/counsel";
	}
	
	// 상담신청 처리
	@PostMapping("/realty/counselok.do")
	public String counselok(counsel_DTO dto, HttpSession session, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			if(session.getAttribute("memail") == null) {	// 세션 만료 등
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 상담자 정보는 세션 값으로 저장
			dto.setCname((String)session.getAttribute("mname"));
			dto.setCemail((String)session.getAttribute("memail"));
			dto.setCtel((String)session.getAttribute("mtel"));
			
			int result = this.counsel_dao.insert_counsel(dto);
			
			if(result > 0) {
				this.pw.write("<script>alert('담당자가 확인 후 해당 상담일시에 맞춰서 연락 드립니다.'); location.href='./index.do';</script>");
			}
			else {
				this.pw.write("<script>alert('상담신청에 실패했습니다. 다시 시도해주세요.'); history.go(-1);</script>");
			}
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 금주분양 매물 상세
	@GetMapping("/realty/week_tails.do")
	public String week_tails(@RequestParam(name = "bidx", defaultValue = "0") int bidx,
			 HttpSession session, Model m, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			// 비로그인 (주소창 직접 접근 차단)
			if(session.getAttribute("memail") == null) {
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 매물 조회
			type_info_DTO tdata = this.type_dao.type_info_detail(bidx);
			
			if(tdata == null) {	// 없는 매물 번호
				this.pw.write("<script>alert('존재하지 않는 매물입니다.'); location.href='./index.do';</script>");
				
				return null;
			}
			
			m.addAttribute("tdata", tdata);
			
			// 예약 여부 확인 -> 방문 예약 / 방문 예약 완료 버튼 전환
			reservation_DTO rdto = new reservation_DTO();
			rdto.setRemail((String)session.getAttribute("memail"));
			rdto.setBidx(bidx);
			m.addAttribute("reserved", this.reserve_dao.reserve_count(rdto));
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return "realty/week_tails";
	}
	
	// 방문 예약 화면
	@GetMapping("/realty/reservation.do")
	public String reservation(@RequestParam(name = "bidx", defaultValue = "0") int bidx,
			  HttpSession session, Model m, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			if(session.getAttribute("memail") == null) {	// 비로그인
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			type_info_DTO tdata = this.type_dao.type_info_detail(bidx);
			
			if(tdata == null) {	// 없는 매물
				this.pw.write("<script>alert('존재하지 않는 매물입니다.'); location.href='./index.do';</script>");
				
				return null;
			}
			
			// 이미 예약한 매물
			reservation_DTO rdto = new reservation_DTO();
			rdto.setRemail((String)session.getAttribute("memail"));
			rdto.setBidx(bidx);
			
			if(this.reserve_dao.reserve_count(rdto) > 0) {
				this.pw.write("<script>alert('이미 방문예약한 매물입니다.'); location.href='./week_tails.do?bidx=" + bidx + "';</script>");
				
				return null;
			}
			
			m.addAttribute("tdata", tdata);
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return "realty/reservation";
	}
	
	// 방문 예약 등록
	@PostMapping("/realty/reservationok.do")
	public String reservationok(reservation_DTO dto, HttpSession session, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			if(session.getAttribute("memail") == null) {	// 비로그인
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 방문자 정보는 세션 값으로 저장
			dto.setRemail((String)session.getAttribute("memail"));
			dto.setRname((String)session.getAttribute("mname"));
			dto.setRtel((String)session.getAttribute("mtel"));
			
			// 중복 예약 확인
			if(this.reserve_dao.reserve_count(dto) > 0) {
				this.pw.write("<script>alert('이미 방문예약한 매물입니다.'); location.href='./week_tails.do?bidx=" + dto.getBidx() + "';</script>");
				
				return null;
			}
			
			int result = this.reserve_dao.insert_reserve(dto);
			
			if(result > 0) {
				this.pw.write("<script>alert('방문예약이 등록되었습니다.'); location.href='./week_tails.do?bidx=" + dto.getBidx() + "';</script>");
			}
			else {
				this.pw.write("<script>alert('방문예약에 실패했습니다. 다시 시도해주세요.'); history.go(-1);</script>");
			}
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 방문 예약 확인
	@GetMapping("/realty/reservation_check.do")
	public String reservation_check(@RequestParam(name = "bidx", defaultValue = "0") int bidx,
			HttpSession session, Model m, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			if(session.getAttribute("memail") == null) {	// 비로그인
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 내 예약 조회
			reservation_DTO rdto = new reservation_DTO();
			rdto.setRemail((String)session.getAttribute("memail"));
			rdto.setBidx(bidx);
			reservation_DTO rdata = this.reserve_dao.reserve_detail(rdto);
			
			if(rdata == null) {	// 예약 내역 없음
				this.pw.write("<script>alert('방문예약 내역이 없습니다.'); location.href='./index.do';</script>");
				
				return null;
			}
			
			// 아파트명 출력용 매물 정보
			type_info_DTO tdata = this.type_dao.type_info_detail(bidx);
			
			m.addAttribute("rdata", rdata);
			m.addAttribute("tdata", tdata);
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return "realty/reservation_check";
	}
	
	// 방문예약 리스트
	@GetMapping("/realty/reservation_list.do")
	public String reservation_list(HttpSession session, Model m, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			if(session.getAttribute("memail") == null) {	// 비로그인
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			List<reservation_DTO> rlist = this.reserve_dao.reserve_list((String)session.getAttribute("memail"));
			m.addAttribute("rlist", rlist);
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return "realty/reservation_list";
	}
	
	// 방문예약 취소
	@PostMapping("/realty/reservation_cancel.do")
	public String reservation_cancel(@RequestParam(name = "ridx", defaultValue = "0") int ridx,
			 HttpSession session, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			if(session.getAttribute("memail") == null) {	// 비로그인
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			reservation_DTO dto = new reservation_DTO();
			dto.setRidx(ridx);
			dto.setRemail((String)session.getAttribute("memail"));
			int result = this.reserve_dao.reserve_delete(dto);
			
			if(result > 0) {
				this.pw.write("<script>alert('방문예약이 취소되었습니다.'); location.href='./reservation_list.do';</script>");
			}
			else {
				this.pw.write("<script>alert('방문예약 취소에 실패했습니다.'); location.href='./reservation_list.do';</script>");
			}
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 추천분양 게시판 글쓰기 화면
	@GetMapping("/realty/md_board_write.do")
	public String md_board_write(HttpSession session, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		if(session.getAttribute("memail") == null) {	// 비로그인
			try {
				this.pw = res.getWriter();
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
			}
			catch (Exception e) {
				System.out.println(e);
			}
			
			return null;
		}
		
		return "realty/md_board_write";
	}
	
	// 추천분양 게시판 글쓰기 처리
	@PostMapping("/realty/md_board_writeok.do")
	public String md_board_writeok(md_choice_DTO dto,
			@RequestParam(name = "mfile") MultipartFile mfile,
			HttpSession session, HttpServletRequest req, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		try {
			this.pw = res.getWriter();
			
			if(session.getAttribute("memail") == null) {	// 비로그인
				this.pw.write("<script>alert('로그인 후 이용 가능합니다.'); location.href='./login.do';</script>");
				
				return null;
			}
			
			// 썸네일 검사 (필수 / 이미지 / 2MB 이하)
			if(mfile.isEmpty()) {
				this.pw.write("<script>alert('썸네일 이미지를 첨부해주세요.'); history.go(-1);</script>");
				
				return null;
			}
			if(mfile.getContentType() == null || !mfile.getContentType().startsWith("image/")) {
				this.pw.write("<script>alert('이미지 파일만 첨부 가능합니다.'); history.go(-1);</script>");
				
				return null;
			}
			if(mfile.getSize() > 2 * 1024 * 1024) {
				this.pw.write("<script>alert('이미지 크기는 2MB 이하만 가능합니다.'); history.go(-1);</script>");
				
				return null;
			}
			
			// 썸네일 저장 : realty/md_room/시간값.확장자
			String ori_name = mfile.getOriginalFilename();
			String ext = ori_name.substring(ori_name.lastIndexOf("."));
			String new_name = System.currentTimeMillis() + ext;
			String path = req.getServletContext().getRealPath("/realty/md_room/");
			mfile.transferTo(new File(path, new_name));
			dto.setMd_imgs("./md_room/" + new_name);
			
			// 글쓴이 고정
			dto.setMd_writer("관리자");
			
			// 메인 카드용 요약 : 본문에서 태그 제거 후 40자
			String text = dto.getMd_content().replaceAll("<[^>]*>", "").replaceAll("&nbsp;", " ").trim();
			dto.setMd_details(text.length() > 40 ? text.substring(0, 40) + "..." : text);
			
			int result = this.md_dao.mdchoice_insert(dto);
			
			if(result > 0) {
				this.pw.write("<script>alert('추천분양 정보 게시판 게시물이 추가 되었습니다.'); location.href='./md_board.do';</script>");
			}
			else {
				this.pw.write("<script>alert('게시물 등록에 실패했습니다.'); history.go(-1);</script>");
			}
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return null;
	}
	
	// 추천분양 게시판 리스트 출력
	@GetMapping("/realty/md_board.do")
	public String md_board(@RequestParam(name = "page", defaultValue = "1") int page,
			@RequestParam(name = "search", defaultValue = "") String search,
			Model m) {
		int size = 10;	// 페이지당 게시물 수
		search = search.trim();	// 앞뒤 공백 제거
		
		// 전체 글 수 (검색 포함) -> 전체 페이지 수
		int total = this.md_dao.board_count(search);
		int total_page = (int)Math.ceil((double)total / size);
		
		// 잘못된 페이지 번호 보정
		if(page < 1) page = 1;
		if(total_page > 0 && page > total_page) page = total_page;
		
		int start = (page - 1) * size;	// limit 시작 위치
		
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("search", search);
		map.put("start", start);
		map.put("size", size);
		List<md_choice_DTO> mdList = this.md_dao.board_list(map);
		
		m.addAttribute("mdList", mdList);
		m.addAttribute("total", total);
		m.addAttribute("start", start);
		m.addAttribute("page", page);
		m.addAttribute("total_page", total_page);
		m.addAttribute("search", search);	// 검색창 + 페이징 링크에 유지
		
		return null;
	}
	
	// 추천분양 게시판 상세보기
	@GetMapping("/realty/md_board_view.do")
	public String md_board_view(@RequestParam(name = "midx", defaultValue = "0") int midx,
			Model m, ServletResponse res) {
		res.setContentType("text/html;charset=utf-8");
		
		this.md_dao.board_view_up(midx);	// 조회수 +1
		md_choice_DTO mdata = this.md_dao.board_view(midx);
		
		if(mdata == null) {	// 없는 게시물
			try {
				this.pw = res.getWriter();
				this.pw.write("<script>alert('존재하지 않는 게시물입니다.'); location.href='./md_board.do';</script>");
			}
			catch (Exception e) {
				System.out.println(e);
			}
			
			return null;
		}
		
		m.addAttribute("mdata", mdata);
		
		return "realty/md_board_view";
	}
}