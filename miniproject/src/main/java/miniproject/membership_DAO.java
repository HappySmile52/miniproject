package miniproject;

import java.util.List;

import javax.annotation.Resource;

import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.stereotype.Repository;

// 회원정보 DAO

@Repository("membership_DAO")
public class membership_DAO implements membership_mapper {
	@Resource(name="template")
	public SqlSessionTemplate st;
	
	@Override
	public int insert_mem(membership_DTO dto) {	// 회원가입
		int result = 0;
		
		try {
			result = this.st.insert("insert_mem", dto);
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return result;
	}
	
	@Override
	public String email_check(String memail) {	// 이메일 중복체크
		String result = null;
		
		try {
			result = this.st.selectOne("email_check", memail);
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return result;
	}
	
	@Override
	public membership_DTO login_mem(membership_DTO dto) {	// 로그인
		membership_DTO result = null;
		
		try {
			result = this.st.selectOne("login_mem", dto);
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return result;
	}
	
	@Override
	public String email_search(membership_DTO dto) {	// 이메일 찾기
		String result = null;
		
		try {
			result = this.st.selectOne("email_search", dto);
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return result;
	}
	
	@Override
	public String passwd_search(membership_DTO dto) {	// 비밀번호 찾기 (회원 확인)
		String result = null;
		
		try {
			result = this.st.selectOne("passwd_search", dto);
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return result;
	}
	
	@Override
	public int passwd_update(membership_DTO dto) {	// 비밀번호 변경
		int result = 0;
		
		try {
			result = this.st.update("passwd_update", dto);
		}
		catch(Exception e) {
			System.out.println(e);
		}
		
		return result;
	}
	
	@Override
	public membership_DTO select_mem_email(String memail) {	// 이메일로 회원 조회 (카카오 로그인)
		membership_DTO result = null;
		
		try {
			result = this.st.selectOne("select_mem_email", memail);
		}
		catch (Exception e) {
			System.out.println(e);
		}
		
		return result;
	}
}